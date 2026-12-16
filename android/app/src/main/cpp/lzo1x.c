/* Minimal LZO1X safe decompressor for the on-device Scimitar .forge split.
 *
 * forge.py loads this as liblzo2.so through ctypes (lzo1x_decompress_safe), the
 * same entry point the desktop liblzo2 provides, so Android phones need no
 * system liblzo2 and no slow pure-Python decode.  Algorithm follows the LZO1X
 * stream format used by dm/gfx/tools/hvp.py's pure-Python fallback. */

#include <stddef.h>
#include <stdint.h>
#include <string.h>

#define LZO_E_OK 0
#define LZO_E_INPUT_OVERRUN (-4)
#define LZO_E_OUTPUT_OVERRUN (-5)
#define LZO_E_LOOKBEHIND_OVERRUN (-6)
#define LZO_E_EOF_NOT_FOUND (-7)
#define LZO_E_INPUT_NOT_CONSUMED (-8)
#define LZO_E_OUTPUT_NOT_CONSUMED (-9)

int lzo1x_decompress_safe(const uint8_t *src, size_t src_len,
                          uint8_t *dst, size_t *dst_len, void *wrkmem)
{
    (void)wrkmem;
    const uint8_t *ip = src;
    const uint8_t *const ie = src + src_len;
    uint8_t *op = dst;
    uint8_t *const oe = dst + *dst_len;
    unsigned state = 0;
    unsigned t;

#define NEED_IN(n) do { if ((size_t)(ie - ip) < (size_t)(n)) goto input_overrun; } while (0)
#define NEED_OUT(n) do { if ((size_t)(oe - op) < (size_t)(n)) goto output_overrun; } while (0)

    if (src_len == 0) goto input_overrun;
    t = *ip++;
    if (t > 17) {
        size_t lit = (size_t)t - 17;
        NEED_IN(lit);
        NEED_OUT(lit);
        memcpy(op, ip, lit);
        ip += lit;
        op += lit;
        state = lit >= 4 ? 4 : (unsigned)lit;
        NEED_IN(1);
        t = *ip++;
    }

    for (;;) {
        if (t >= 64) {
            size_t dist, len;
            NEED_IN(1);
            dist = (size_t)(((t >> 2) & 7) + ((size_t)*ip++ << 3) + 1);
            len = (size_t)(t >> 5) + 1;
            if (dist > (size_t)(op - dst)) goto lookbehind_overrun;
            NEED_OUT(len);
            if (dist >= len) {
                memcpy(op, op - dist, len);
                op += len;
            } else {
                const uint8_t *m = op - dist;
                for (size_t i = 0; i < len; i++) op[i] = m[i];
                op += len;
            }
            state = t & 3;
        } else if (t >= 32) {
            size_t len, dist;
            if ((t & 31) == 0) {
                size_t extra = 0;
                for (;;) {
                    NEED_IN(1);
                    if (*ip != 0) { extra += *ip++; break; }
                    ip++;
                    extra += 255;
                }
                len = extra + 31 + 2;
            } else {
                len = (size_t)(t & 31) + 2;
            }
            NEED_IN(2);
            unsigned v = (unsigned)ip[0] | ((unsigned)ip[1] << 8);
            ip += 2;
            dist = (size_t)(v >> 2) + 1;
            if (dist > (size_t)(op - dst)) goto lookbehind_overrun;
            NEED_OUT(len);
            if (dist >= len) {
                memcpy(op, op - dist, len);
                op += len;
            } else {
                const uint8_t *m = op - dist;
                for (size_t i = 0; i < len; i++) op[i] = m[i];
                op += len;
            }
            state = v & 3;
        } else if (t >= 16) {
            size_t len, dist;
            if ((t & 7) == 0) {
                size_t extra = 0;
                for (;;) {
                    NEED_IN(1);
                    if (*ip != 0) { extra += *ip++; break; }
                    ip++;
                    extra += 255;
                }
                len = extra + 7 + 2;
            } else {
                len = (size_t)(t & 7) + 2;
            }
            NEED_IN(2);
            unsigned v = (unsigned)ip[0] | ((unsigned)ip[1] << 8);
            ip += 2;
            dist = (size_t)(((unsigned)(t & 8) << 11) + (v >> 2));
            if (dist == 0) break;
            dist += 0x4000;
            if (dist > (size_t)(op - dst)) goto lookbehind_overrun;
            NEED_OUT(len);
            if (dist >= len) {
                memcpy(op, op - dist, len);
                op += len;
            } else {
                const uint8_t *m = op - dist;
                for (size_t i = 0; i < len; i++) op[i] = m[i];
                op += len;
            }
            state = v & 3;
        } else if (state == 0) {
            size_t lit;
            if (t == 0) {
                size_t extra = 0;
                for (;;) {
                    NEED_IN(1);
                    if (*ip != 0) { extra += *ip++; break; }
                    ip++;
                    extra += 255;
                }
                lit = extra + 15 + 3;
            } else {
                lit = (size_t)t + 3;
            }
            NEED_IN(lit);
            NEED_OUT(lit);
            memcpy(op, ip, lit);
            ip += lit;
            op += lit;
            state = 4;
            NEED_IN(1);
            t = *ip++;
            continue;
        } else {
            size_t dist, len;
            NEED_IN(1);
            dist = (size_t)(t >> 2) + ((size_t)*ip++ << 2) + (state < 4 ? 1 : 0x801);
            len = state < 4 ? 2 : 3;
            if (dist > (size_t)(op - dst)) goto lookbehind_overrun;
            NEED_OUT(len);
            {
                const uint8_t *m = op - dist;
                for (size_t i = 0; i < len; i++) op[i] = m[i];
                op += len;
            }
            state = t & 3;
        }

        if (state) {
            NEED_IN(state);
            NEED_OUT(state);
            memcpy(op, ip, state);
            ip += state;
            op += state;
        }
        NEED_IN(1);
        t = *ip++;
    }

    if (ip != ie) {
        /* Some LZO streams leave a single EOF byte? No: LZO1X consumes exactly
           through the 0x11 0x00 0x00 end marker; reject trailing bytes. */
        goto input_not_consumed;
    }
    *dst_len = (size_t)(op - dst);
    return LZO_E_OK;

input_overrun:
    *dst_len = (size_t)(op - dst);
    return LZO_E_INPUT_OVERRUN;
output_overrun:
    *dst_len = (size_t)(op - dst);
    return LZO_E_OUTPUT_OVERRUN;
lookbehind_overrun:
    *dst_len = (size_t)(op - dst);
    return LZO_E_LOOKBEHIND_OVERRUN;
input_not_consumed:
    *dst_len = (size_t)(op - dst);
    return LZO_E_INPUT_NOT_CONSUMED;
}