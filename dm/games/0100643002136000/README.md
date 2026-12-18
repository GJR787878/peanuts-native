# Resident Evil Revelations (`0100643002136000`)

Update 1.0.1 (v65536), the complete package (full RomFS, 16,275 files, 12.02 GB), SDK 1.6.0. Capcom's MT Framework on NVN. Modules `main`, `subsdk0` (NintendoSDK_libcurl), `subsdk1` (NintendoSDK_movie), `subsdk2` (nn::swkbd), `subsdk3` (NintendoSDK_NVN), `subsdk4` (nn::sf) and `sdk`; the NPDM declares a 39-bit address space and 0 MB of system resource. All files are under `nativeNXx64/` (2,853 MT Framework ARC archives, 9,677 Opus sound files, 915 `.gmd` texts, 85 movies).

## Status

Provisional profile. The PC rewrite finishes all seven modules with the jump-table recognizer in pull request #856 (`main+0x8bb5fc` is `tbnz w17,#3; and x18,x17,#0xf; ldrsw x18,[x13,x18,lsl #2]; add x18,x18,x13; br x18`; without it `patch_nso.py` stops at `assert tgt`). The split reads 121,428 MT Framework SPK shaders (60,714 pixel, 60,714 vertex) from `nativeNXx64/sa/NX_64/root.arc` (ARC version 9, headed SPK records). The Android pack and its Vulkan shader library were built on a PC (560.4 MiB in all); not yet run on a phone.

## Tested on

No phone run yet. PC split: full split 235 s (16,275 RomFS files) and targeted split 24 s (1 file), the four tables byte for byte; 121,428 shaders, 121,428 variation pairs (60,714 vertex shaders paired with a cover of two pixel shaders, `5ef89439103ae805` and `038787a12bd5048c`). Vulkan shader library: 121,428 of 121,428 shaders translated (60,714 pixel and 60,714 vertex), 121,537 modules, every one valid for `spirv-val --target-env vulkan1.3`; `dmsh_vk.lib` is 537.5 MB (1717.5 MB of SPIR-V before compression), copied into the 560.4 MiB Android pack.

## Builds

| Version | `main` | `subsdk0` | `subsdk1` | `subsdk2` | `subsdk3` | `subsdk4` | `sdk` |
|---|---|---|---|---|---|---|---|
| 1.0.1 (v65536) | `99e56e5136a1316b0fe9e3fb6dd2dd2f` | `51b3e7996b61c8c5b3a253e89c5ba195` | `17a56a3f438a0053cdb360b37a77c603` | `d4da6f7b01db9fdb76786e46b24c797d` | `1686ae4b62a9c6a3b6ee7a9187ee4932` | `b43e2fdcf4b3fad2eb10e3680981223f` | `972cc2555ec0d6a03473f8c0b03e2413` |

1.0.1 is the profile's package build. The base game alone is not listed.

## Files and shaders

- `nativeNXx64/sa/NX_64/root.arc` is the only RomFS file holding shaders: 121,428 MT Framework SPK entries (ARC version 9, headed SPK records; the reader is in `dev` through #2756). `shader_files.tsv` names it.
- `nativeNXx64/archive/`, `nativeNXx64/demo/`, `nativeNXx64/sound/`, `nativeNXx64/msg/`, `nativeNXx64/dlc/`, `nativeNXx64/system/`, `nativeNXx64/splash/`, `nativeNXx64/game/` and `nativeNXx64/id_bhr/` hold the rest of the 12.02 GB RomFS.
- Targeted split (`DM_SPLIT_TARGETED=1`): 1 of 16,275 RomFS files read; full split 235 s, targeted split 24 s; both give the profile's four tables byte for byte and the same split package (by SHA-256).

## Memory

The survey's provisional guesses: `mem_reserve 0x100000000`, `mem_alias 0x10000000`, `sys_resource 0x0`, `address_space 39`; not yet checked by a device run.

## Frame rate

`present_interval display`, `fps_target 60`, `fps_modes 20,30,40,45,60,90,120`, and an engine frame-limit row (`fps_lock`, `fps_f32`) that writes the selected cap into the game's own FrameWork limiter. The Switch game runs 60 fps; MT Framework is time-based on PC (the PC build's Frame Rate offers 30/60/120/Variable, so higher rates keep 1x game speed).

The 60 is the game's own limiter, not the host: at a 120 Hz panel the host presents every 8.33 ms (acquire pacer 8.334 ms, ADPF 8.3 ms) yet the game holds 60.0 fps with the GPU only ~3.5 ms busy. The limiter is the FrameWork pacing wait at `main+0x98f784`: it reads a float fps target from the global `main+0x14a2f68` → +0x48 and waits to `1000/fps` ms (gated by the object's `+0x2f`/`+0x29`/`+0x2a` flags). The `fps_lock` row is `fps_f32 0x14a2f68/0x0/0x48` (the pointer at `main+0x14a2f68`, then the pointer at that +0x0, then the float field at +0x48). The static default there is 30.0; the row writes the selected cap over it, so 90/120 unlock it once the pacing is active in play.

## First phone run (1.3.35)

The frame limit list took: the launcher set `DM_FPS_LIMIT=120` and moved the panel to 120 Hz. Boot then stopped before the first frame: `[RED] sf: the game connects to service irs itself, which the host does not serve`, then `CRASH sig=11 addr=0 pc=main+0xacd240`: the game's statically linked `nn::irsensor` client (SDK 1.6.0 keeps `nn::irsensor` inside `main`, not the `sdk` module, so the host's `nn::irsensor` hooks cannot reach it) connects to the `irs` service at boot (`main+0xaced8c`, string "irs" at `0x10f5f18`) and reads the returned `IIrSensorServer` proxy without a null check (`main+0xacd240`). Fix: `irs` is in `sf_served` (hle_sf.c): a host session that answers success with zeroed output, as a console whose `irs` service exists and has no camera. Not yet re-run on a phone.

## Open

- A phone run and its log: boot, title, a save, shader preparation and frame times; the smoke route (`smoke.tsv`) is written from that run.
- Memory and heap checks on the device.
- The profile depends on pull request #856 (the `jump_masked_tbnz` jump-table recognizer) before it can be submitted.