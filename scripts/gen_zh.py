#!/usr/bin/env python3
"""Regenerates android/app/src/main/java/dev/peanuts/ui/Zh.java from
android/app/src/main/assets/zh.tsv and zh_patterns.tsv (the editable tables:
English<TAB>Chinese).  Patterns use %s for a dynamic piece of a sentence; the
literal text around each %s is matched at the start/end and in order, so a
sentence built with a game name or a number can still be translated without
touching every call site.

    python3 scripts/gen_zh.py [<peanuts check out>]
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else '.').resolve()
TSV = ROOT / 'android/app/src/main/assets/zh.tsv'
PAT = ROOT / 'android/app/src/main/assets/zh_patterns.tsv'
FRAG = ROOT / 'android/app/src/main/assets/zh_fragments.tsv'
OUT = ROOT / 'android/app/src/main/java/dev/peanuts/ui/Zh.java'


def unescape(s):
    def one(m):
        g = m.group(1)
        if g.startswith('u'):
            return chr(int(g[1:], 16))
        return {'n': '\n', 't': '\t', 'r': '\r', '"': '"', '\\': '\\'}[g]
    return re.sub(r'\\(u[0-9a-fA-F]{4}|n|t|r|"|\\)', one, s)


def jesc(s):
    return s.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n').replace('\t', '\\t').replace('\r', '\\r')


def read_tsv(path):
    rows = []
    if not path.exists():
        return rows
    seen = set()
    for line in path.read_text(encoding='utf-8').splitlines():
        if not line.strip() or line.startswith('#'):
            continue
        parts = line.split('\t')
        if len(parts) != 2:
            continue
        key = unescape(parts[0])
        if key in seen:
            continue
        seen.add(key)
        rows.append((key, unescape(parts[1])))
    return rows


rows = read_tsv(TSV)
frags = [(k, v) for k, v in read_tsv(FRAG) if len(k) >= 2 and k.strip()]
frags.sort(key=lambda kv: -len(kv[0]))
pats = []
for en, zh in read_tsv(PAT):
    if '%s' not in en:
        raise SystemExit(f'pattern without %s: {en!r}')
    if en.count('%s') != zh.count('%s'):
        raise SystemExit(f'placeholder count mismatch: {en!r} -> {zh!r}')
    pats.append((en, zh))
pats.sort(key=lambda kv: -sum(len(p) for p in kv[0].split('%s')))

out = [
    'package dev.peanuts.ui;', '',
    'import java.util.HashMap;', 'import java.util.Map;', '',
    "/** PEANUTS: the app's Chinese strings (assets/zh.tsv and zh_patterns.tsv are the editable copies,",
    ' *  scripts/gen_zh.py generates this file). A string that is not in the table falls through unchanged. */',
    'public final class Zh {',
    '    private Zh() {}', '',
    '    private static String lookup(String s) {',
    '        String v = TABLE.get(s);',
    '        if (v != null) return v;',
    '        for (P p : PATTERNS) { v = p.apply(s); if (v != null) return v; }',
    '        return fragments(s);',
    '    }', '',
    '    public static CharSequence t(CharSequence s) {',
    '        if (s == null) return null;',
    '        String v = lookup(s.toString());',
    '        return v != null ? v : s;',
    '    }', '',
    '    public static String t(String s) {',
    '        if (s == null) return null;',
    '        String v = lookup(s);',
    '        return v != null ? v : s;',
    '    }', '',
    '    /** The English a Chinese string came from: Settings places its rows by their English titles, so the',
    '     *  text it reads back from a row (already Chinese) is turned back before it looks the row up. */',
    '    public static CharSequence[] all(CharSequence[] a) {',
    '        if (a == null) return null;',
    '        CharSequence[] out = new CharSequence[a.length];',
    '        for (int i = 0; i < a.length; i++) out[i] = t(a[i]);',
    '        return out;',
    '    }', '',
    '    /** Every label of an array, translated (a list of choices handed to a dialog) */',
    '    public static String[] all(String[] a) {',
    '        if (a == null) return null;',
    '        String[] out = new String[a.length];',
    '        for (int i = 0; i < a.length; i++) out[i] = t(a[i]);',
    '        return out;',
    '    }', '',
    "    /** How many strings the tables hold (the app's self-check line says it) */",
    '    public static int size() { return TABLE.size() + PATTERNS.length; }', '',
    '    public static String en(String s) {',
    '        if (s == null) return null;',
    '        String v = EN.get(s);',
    '        return v != null ? v : s;',
    '    }', '',
    '    private static final Map<String, String> TABLE = new HashMap<>();',
    '    private static final Map<String, String> EN = new HashMap<>();', '',
    '    private static void put(String k, String v) {',
    '        TABLE.put(k, v);',
    '        EN.putIfAbsent(v, k);',
    '    }', '',
    '    static {',
]
out += [f'        put("{jesc(k)}", "{jesc(v)}");' for k, v in rows]
out += [
    '    }', '',
    '    /** A sentence with %s placeholders: literal parts around the placeholders, from both languages. */',
    '    private static final class P {',
    '        final String[] lit, out;',
    '        final int n;',
    '        P(String en, String zh) {',
    '            lit = en.split("%s", -1); out = zh.split("%s", -1); n = lit.length - 1;',
    '        }',
    '        String apply(String s) {',
    '            int sn = s.length();',
    '            if (sn < lit[0].length() + lit[n].length() || !s.startsWith(lit[0]) || !s.endsWith(lit[n])) return null;',
    '            int pos = lit[0].length(), limit = sn - lit[n].length();',
    '            String[] caps = new String[n];',
    '            for (int i = 1; i < n; i++) {',
    '                int at = s.indexOf(lit[i], pos);',
    '                if (at < 0 || at + lit[i].length() > limit || at == pos) return null;',
    '                caps[i - 1] = s.substring(pos, at);',
    '                pos = at + lit[i].length();',
    '            }',
    '            if (limit <= pos) return null;',
    '            caps[n - 1] = s.substring(pos, limit);',
    '            StringBuilder b = new StringBuilder(sn);',
    '            for (int i = 0; i < n; i++) { b.append(out[i]).append(caps[i]); }',
    '            b.append(out[n]);',
    '            String r = b.toString();',
    '            return r.equals(s) ? null : r;',
    '        }',
    '    }', '',
    '    private static final P[] PATTERNS = {',
]
out += [f'        new P("{jesc(en)}", "{jesc(zh)}"),' for en, zh in pats]
out += [
    '    };', '',
    '    /** Fragments of sentences built with + at the call sites (a name or a number in the middle). */',
    '    private static final Map<String, String> FRAG = new HashMap<>();',
    '    private static final Map<Character, String[]> BY_FIRST = new HashMap<>();',
    '    static {',
]
for k, v in frags:
    out.append(f'        FRAG.put("{jesc(k)}", "{jesc(v)}");')
out += [
    '        for (String k : FRAG.keySet()) {',
    '            char c = k.charAt(0);',
    '            String[] old = BY_FIRST.get(c);',
    '            String[] nw = old == null ? new String[1] : java.util.Arrays.copyOf(old, old.length + 1);',
    '            nw[nw.length - 1] = k; BY_FIRST.put(c, nw);',
    '        }',
    '        for (char c : BY_FIRST.keySet()) java.util.Arrays.sort(BY_FIRST.get(c), (a, b) -> b.length() - a.length());',
    '    }', '',
    '    private static String fragments(String s) {',
    '        int n = s.length();',
    '        if (n == 0) return null;',
    '        StringBuilder b = null; int i = 0;',
    '        while (i < n) {',
    '            String[] cands = BY_FIRST.get(s.charAt(i));',
    '            String hit = null;',
    '            if (cands != null) for (String k : cands) if (s.startsWith(k, i)) { hit = k; break; }',
    '            if (hit != null) {',
    '                if (b == null) { b = new StringBuilder(n + 16); b.append(s, 0, i); }',
    '                b.append(FRAG.get(hit)); i += hit.length(); continue;',
    '            }',
    '            if (b != null) b.append(s.charAt(i));',
    '            i++;',
    '        }',
    '        String r = b == null ? null : b.toString();',
    '        return r != null && !r.equals(s) ? r : null;',
    '    }', '}', '',
]
OUT.write_text('\n'.join(out), encoding='utf-8')
print(f'{len(rows)} entries, {len(pats)} patterns -> {OUT.relative_to(ROOT)}')
