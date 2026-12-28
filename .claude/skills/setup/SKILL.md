---
name: setup
description: Prepare a new computer for working on NOCLIP - checks GitHub sign-in, Java 21 and the first build. Use on a fresh clone or when building fails because something is missing.
---
Check each point, and fix or explain only what is missing:
1. `gh auth status`. Not signed in: ask the user to type `! gh auth login`, then run `gh auth setup-git`.
2. `git config user.name` and `user.email`. Empty: set them for this repository only. Offer GitHub's private address, `<id>+<login>@users.noreply.github.com` (`gh api user`).
3. `java -version` must be 21.
4. `./gradlew build` (Windows: `gradlew.bat build`). The first time downloads Minecraft and takes several minutes. The jar is in `build/libs/`.
5. Only for textures, models or sounds: `sh tools/get-sources.sh` (1.1 GB) and Python 3.12 with numpy, pillow, scipy, trimesh, meshoptimizer.
6. Hidden test games: see `tools/test/README.md`. They were made for Linux. Without them use `./gradlew runClient`.
