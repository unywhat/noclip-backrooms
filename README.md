# NOCLIP: The Backrooms

A horror mod for Minecraft 1.21.1 (NeoForge 21.1.x). It adds 26 levels: 0 to 14, 19, 21, 22, 24, 25, 33, 37, 188, Fun, "!" and the Hub.
There are no spoilers about the creatures here. Find out yourself.

**Warning:** darkness, flickering light, loud sudden sounds and jumpscares. See "Settings" to turn these down.

## Install
Put `noclip-backrooms-1.21.1-1.12.0.jar` into the `mods` folder. In multiplayer the server and every player need it.
Nothing else is required. Simple Voice Chat is supported and optional. Sodium, Iris, JEI and Jade can stay installed.

## Play
- **Getting in:** play normally. The first time, a spot on a wall or on the ground close to you starts to flicker after about 10 minutes (`firstFallMinutes`). Touch it, or wait a minute, and you fall out of the world. After that it is rare. Nothing in your world is changed. Suffocating in a block works too, and so does `/backrooms enter`.
- **Getting out:** every level has an exit, about 500 blocks from where you arrive. Look for arrows and green exit signs. Arrow up: go on past that wall. Arrow down: turn around. Friends who stand close fall in with you.
- **Keys:** a Level Key opens a locked door anywhere and leads to the level on its label. Hold it in your hand. Usually it breaks.
- **Light:** the flashlight is held in either hand, right click switches it, or `G` from anywhere. It uses batteries. Flashlight, battery, lantern, camcorder and glow sticks can also be crafted.
- **Dying:** you keep your things and wake up close to where it happened.
- **Size:** some places are far bigger than they should be. A gap without a floor drops you somewhere else in the same level.
- **Throwing:** right click throws a glowstick, R throws whatever you hold. Things that hunt by ear go and look, unless they are attacking already.
- **First aid kit:** if you fall, hold right click to get up without help. It uses up one kit.
- **Lockers** hide you, if nothing saw you get in and you stay quiet.
- **Places on the way:** small rooms with supplies, tasks and pages. Some pages belong together. There is more than one way for it to end, and not all of them are good. A bad ending always warns you first. It takes you back to Level 0 without the things you found in the backrooms; everything else you carry stays yours.
- **Side roads:** some doors in the main levels lead to levels beside the main road. They look like all the others, so try them.
- **With friends:** when one of you falls, somebody else can help them up: hold right click on them. Don't expect to stay together.
- **Sound matters.** Running is loud, sneaking is not. With Simple Voice Chat, talking counts too.

## Commands (operators)
`/backrooms enter [player]`, `sign` (the flickering spot), `level <0..14|19|21|22|24|25|33|37|188|fun|run|hub>`, `home`, `exit`, `blackout`, `place`, `landmark` (where the closest secret landmark is), `ending <what>` (spoilers), `stalk <what>` (spoilers), `quiet <true|false>`, `summon <id>`

## Settings
`config/noclip-common.toml`: random falls, how often and how hard creatures attack, `stalker` (how often something follows you), `revive`, `splitGroups`, `badEndings`, voice features.
`config/noclip-client.toml`: jumpscares, less flashing, film grain, tape look, brightness, beam quality (lower is faster).

## Voice chat and privacy
With `voices = true` the server remembers a few short pieces of what players say, only in memory. They are gone when the server stops. Set it to `false` to switch this off.

## Graphics
The levels use the mod's own renderer: real shadows, light bouncing off walls, haze and wet floors. Veil is not needed.
Iris shader packs are switched off inside the levels and come back when you leave.

## Build
`./gradlew build`. The scripts in `tools/` make the textures, models and sounds from the downloaded sources.

## Credits
- Level numbers and themes follow the community's [Backrooms Wiki](https://backrooms.fandom.com/wiki/Level_0). Levels 12, 13, 14, 19, 21, 22, 24, 25, 33 and 188, the Hub, the Level Keys and the outposts take their ideas from the [Backrooms Wiki on Wikidot](https://backrooms-wiki.wikidot.com) (CC BY-SA 3.0). The creatures, texts and layouts are original.
- Materials: [ambientCG](https://ambientcg.com) and [Poly Haven](https://polyhaven.com), CC0. Props: Poly Haven, CC0.
- Sounds: every sound is made from real recordings of the [FSD50K](https://zenodo.org/records/4060432) collection, all CC0. `SOUND_CREDITS.txt` in the jar names each one.
