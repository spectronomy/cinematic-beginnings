<p align="center">
  <img src="docs/media/banner.png" alt="Cinematic: Beginning logo against an End landscape" width="960">
</p>

<p align="center">
  <a href="https://modrinth.com/project/cinematic-begginings"><img src="docs/media/links/modrinth.png" alt="Project on Modrinth" width="66"></a>
  <a href="https://github.com/spectronomy/cinematic-beginnings"><img src="docs/media/links/github.png" alt="Source on GitHub" width="66"></a>
  <picture><img src="docs/media/links/curseforge.png" alt="CurseForge" width="66"></picture>
</p>

# Cinematic: Beginning

A mod for **Minecraft Java Edition** on NeoForge 1.21.1, Forge 1.20.1, and Fabric 1.20.1, 1.21.1, 1.21.11, 26.1.1, 26.1.2, 26.2, and 26.3 that plays a short cinematic the first time you enter a world. Each intro leads into the terrain around your spawn and hands control back in first person. The cinematic uses your Minecraft skin or, on supported builds up to Minecraft 1.21.1, your Figura avatar.

<p align="center">
  <img src="docs/media/into-the-unknown.gif" alt="Into the Unknown preview with an animated purple rift" width="48%">
  <img src="docs/media/a-new-chapter.gif" alt="A New Chapter preview with an animated book on a lectern" width="48%">
</p>

- **Into the Unknown** places a glowing rift near spawn, with a colour you can change in settings.
- **A New Chapter** turns the pages of an illustrated book and brings the camera into the world through its final picture.

The client needs **YetAnotherConfigLib v3**. Fabric also requires **Fabric API** and **Forge Config API Port**. A server-side install adds server-wide intro settings and the operator replay command. [YACL on Modrinth](https://modrinth.com/mod/yacl)

## Develop locally

Use the included Gradle wrapper with **JDK 25** available for Gradle. Minecraft 1.20.1 uses **Java 17**, 1.21.x uses **Java 21**, and 26.x uses **Java 25**. On Windows, use `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew :1.21.1-neoforge:runClient
./gradlew build
./gradlew check
```

The build places the JAR for each loader in `versions/<target>/build/libs/`. To check the cinematic itself, run the autotest. It creates a test world and saves scene frames in `run-autotest/<target>/screenshots/`.

```sh
./gradlew :1.21.1-neoforge:runAutotest -Pscenes=all
./gradlew :1.21.1-neoforge:runAutotest -Pscenes=newchapter
```

## Add-ons, themes & server setup

- **Add an intro.** Start with [`RegisterScenesEvent`](src/main/java/cinematicarrival/api/RegisterScenesEvent.java) and the [example scene](src/test/java/cinematicarrival/api/ExampleAddonScene.java). Add-ons can register a new scene, replace a built-in one, and listen for [`FilmEvent`](src/main/java/cinematicarrival/api/FilmEvent.java). [Add-on API guide](docs/ADDONS.md)
- **Give a pack its own look.** Ship default intro settings or use a theme to change the book pages, dialogue, and music. Server owners can pick an intro for newcomers and supply their own welcome text. [Modpack and server guide](docs/MODPACKS.md)

## Report a problem

Include your Minecraft, mod loader, and mod versions, the scene that was playing, and the steps to reproduce it. If you use shaders or a custom avatar, include their names and attach the relevant part of `latest.log` if available. [Open an issue](https://github.com/spectronomy/cinematic-beginnings/issues)

## License

This project uses **Spectronomy Mod Permissions License 1.0 (SMPL 1.0)**. [Read the license](https://gist.github.com/spectronomy/d6300e6d21e6316047347202bca5bba5/62d8d790ba3eda82ded73c9742ac02968908bd32)
