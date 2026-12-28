Hidden test games for NOCLIP. Working copy: `~/.cache/noclip-test` (about 1.5 GB, on disk). To set it up again:
1. Copy this folder there. `py/`: a Python venv with numpy and pillow.
2. Unpack `~/cosmonautics-backup/test-harness-2/game.tar.zst` into `base/`, replace `base/g/game/mods` with the mods of the "Horror" instance (without Essential, dynamic-fps and noclip), and set `earlyWindowControl = true` in `base/g/game/config/fml.toml`.
3. Unpack `display-packages/*.zst` into `hl/pk/` (cage and wlroots), and `helper/META-INF` into `helper/out/`.
4. `zsh build.sh` builds the mod and the helper, `zsh run.sh <name>` plays `t/<name>.txt`. `VANILLA=1`: without other mods. Two players: LA and LB, LB with JOIN, PNAME and PID2.
