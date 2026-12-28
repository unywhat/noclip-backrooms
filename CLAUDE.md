# NOCLIP: The Backrooms
Horror mod for Minecraft 1.21.1, NeoForge 21.1, Java 21. Two people work on it, each with their own Claude Code. `README.md` is for players.

## Working together
- Before a new task: `git status`, `git fetch`, and on a clean `main` `git pull --ff-only`. Then `gh pr list`. If an open pull request touches the same files as your task, tell the user before you start.
- One task, one branch, never commit on `main`. When a change is finished and tested, offer to send it with the `share` skill.
- Every pull request is built and checked on GitHub. A person merges it.
- Many lines in this code are very long, so two people in one file means conflicts. Prefer new files for new things. Keep pull requests small, and don't reformat existing code.

## Rules of the owners
- Sounds are real downloaded recordings, never synthesized. CC0 only, and every one is in `SOUND_CREDITS.txt`. Editing them is fine.
- No spoilers in messages, commit titles or the README: creatures, events, story, landmarks, endings. Only if somebody asks. In pull requests put them under "Spoilers".
- Realistic, not pixelated. Creatures must not repeat each other's abilities. Levels should not feel repetitive.
- Wiki content is CC BY-SA: take ideas and names, write own texts and designs, credit the wiki.

## Things that break worlds or multiplayer
- New levels go to the END of `Levels.java`: players remember them by position (32 at most).
- New materials and props go to the END of `noclip_materials.json` / `noclip_props.json`. The order in the json counts. It differs from `make_materials.py`.
- Changed network packets: raise the version in `Net.java`.
- Players' normal Minecraft items must survive every ending.

## Where things are (`src/main/java/dev/noclip`)
`Levels` levels, doors, creatures per level. `gen/` world: `Builders`, `Towns`, `More` one class per level, `Wild` huge places, `Marks` and `Outside` landmarks, `Places` small rooms. `entity/Creature` all creatures. `Director` when something happens, `Stalk` the one that follows. `Finale`, `Story`, `RedHall` endings. `Actions` using things. `client/Pipeline`, `LightVolume` and `glsl/` the renderer.
Texts: `tools/lang.json`. Then run `python3 tools/make_data.py src/main/resources`: it writes lang, dimensions, sounds.json and recipes. Never edit those by hand.

## Known traps
- Creatures need `setOnGround(true)` before `createPath` right after spawning.
- The inventory is already empty in LivingDropsEvent, save it in LivingDeathEvent.
- The light grid is 48 blocks high: lamps far above the player stay black.
- Props with `LIVE` are real doors, all others are decoration.

## Testing
`./gradlew build`, `python3 tools/check.py`, then look at it in the game: `/backrooms level <id>`, `exit`, `landmark`, `quiet true`, `summon <id>`. On Linux `tools/test` plays hidden games with scripts and screenshots. Say plainly what was not tested.
