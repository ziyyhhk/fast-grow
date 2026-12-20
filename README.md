# Fast Grow

Minecraft mods by [ziyyhhk](https://github.com/ziyyhhk).

A Fabric mod for Minecraft 1.21.1 that speeds up growth.

## Download the jar

The `.jar` is built on GitHub, never on your machine:

1. Open the **Actions** tab of this repo.
2. Open the latest **Build** run.
3. Download the `fastgrow-jar` artifact.

## Requirements

- Minecraft 1.21.1
- [Fabric Loader](https://fabricmc.net/use/)
- [Fabric API](https://modrinth.com/mod/fabric-api)

## Development

GitHub Actions builds the mod. No Gradle install is needed locally to
contribute changes: push a commit and the workflow at
`.github/workflows/build.yml` compiles the mod and uploads the jar.

If you want to build locally anyway, install Gradle 8.10 and Java 21, then run:

```sh
gradle build
```

## License

MIT
