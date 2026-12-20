# Fast Grow

Minecraft mods by [ziyyhhk](https://github.com/ziyyhhk).

A **server-side only** Fabric mod for Minecraft **26.1** that makes crops and other
growable plants grow **1.5x faster**.

## How it works

- Every growable plant gets one extra vanilla random tick with a 50% chance,
  for 1.5x average growth: crops, stems, nether wart, cocoa, sweet berries,
  sugar cane, bamboo, kelp, saplings, mushrooms and cactus.
- No new blocks, items or packets. Vanilla clients can join the server without
  installing anything. Only the server needs the mod.

## Download the jar

The `.jar` is built on GitHub, never on your machine:

1. Open the **Actions** tab of this repo.
2. Open the latest **Build** run.
3. Download the `fastgrow-jar` artifact.

## Requirements

- Minecraft **26.1** server (built against 26.1)
- [Fabric Loader](https://fabricmc.net/use/) 0.20.1+
- Java 25

Fabric API is **not** required.

## Development

GitHub Actions builds the mod. No Gradle install is needed locally:
push a commit and `.github/workflows/build.yml` compiles the mod, uploads the
jar, and boots a real Fabric server to smoke-test it.

If you want to build locally anyway, install Gradle 9.9.4 and Java 25, then run:

```sh
gradle build
```

## License

MIT
