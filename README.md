# Fast Grow

Minecraft mods by [ziyyhhk](https://github.com/ziyyhhk).

A **server-side only** Fabric mod for Minecraft **26.1** that makes crops and other
growable plants grow **1.5x faster**.

## How it works

- Growable plants get extra vanilla random ticks, for faster growth:
  crops, stems, nether wart, cocoa, sweet berries, sugar cane, bamboo, kelp,
  saplings, mushrooms and cactus.
- Default speed is **1.5x**. Change it in `config/fastgrow.properties` on the
  server:

  ```properties
  # how many times faster plants grow: 1.0 = vanilla, 2.0 = twice as fast
  growth-multiplier=1.5
  ```

  Changes apply live within a few seconds, no restart needed. Values are
  clamped: multiplier 1.0 - 100.0, extra ticks 0 - 512, radius 0 - 1024.
- `extra-random-ticks` (default 32): extra growth attempts per farm section
  per tick, so growth doesn't wait for rare vanilla random ticks.
- `player-radius` (default 128): targeted growth only runs within this many
  blocks of a player. 0 = everywhere. When nobody is online it runs everywhere.
- Check the server log on startup:
  - `Fast Grow initialized: growth multiplier ...`
  - `Fast Grow config: <path>` - edit exactly that file
  - `Fast Grow is active: extra growth ticks are being applied` - appears once
    the mod starts granting extra ticks
  If you don't see the first line, the mod is not installed on that server.
- No new blocks, items or packets. Vanilla clients can join the server without
  installing anything. Only the server needs the mod.
- The overhead is one extra random tick on growable blocks, so there is no
  measurable lag even with many farms.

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
