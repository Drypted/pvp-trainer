# PVP Trainer

This is a mod that can be used to train yourself in PVP. This is compatible with Carpet PVP, so you can use Theobald's PVP Practice Map.

## Why

When I changed my keybinds, it was tough for me to get used to those keybinds. I created this mod at that time to help me get used to those. Now I changed my keybinds again, and I had to start from scratch. Therefore, I decided to put more effort into creating a mod that could be useful for others as well.

## Dependencies

- Cloth Config
- Mod Menu (Optional but recommended)

## Supported Versions

Multi-version builds are powered by [Stonecutter](https://stonecutter.kikugie.dev/). A separate jar is built for every version below.

| Minecraft Version | Supported |
| :---------------: | :-------: |
|      1.20         |     ✅    |
|      1.20.1       |     ✅    |
|      1.20.2       |     ✅    |
|      1.20.3       |     ✅    |
|      1.20.4       |     ✅    |
|      1.20.5       |     ✅    |
|      1.20.6       |     ✅    |
|      1.21         |     ✅    |
|      1.21.1       |     ✅    |
|      1.21.2       |     ✅    |
|      1.21.3       |     ✅    |
|      1.21.4       |     ✅    |
|      1.21.5       |     ✅    |
|      1.21.6       |     ✅    |
|      1.21.7       |     ✅    |
|      1.21.8       |     ✅    |
|      1.21.9       |     ✅    |
|      1.21.10      |     ✅    |
|      1.21.11      |     ✅    |
|      26.1         |     ✅    |
|      26.1.1       |     ✅    |
|      26.1.2       |     ✅    |
|      26.2         |     ✅    |
|      26.3         |     ✅    |
|      26.4         |     ✅    |
|      26.4.1       |     ✅    |

## Features

- Shows the last pressed key on screen
- Show weather Is Sprinting.
- Shows mouse button clicks (Left and Right)
- Shows hotbar keybind overlay (1–9)
- Client-side

### v1.2

- Shows Pitch Angle
- Predefined Label Positions
- Removed Percent Positioning
  - `TOP_LEFT`
  - `TOP_RIGHT`
  - `BOTTOM_LEFT`
  - `BOTTOM_RIGHT`
  - `ABOVE_HOTBAR`

## Upcoming Features (Hopefully, no promises ;) )

- A way to visualize attribute swapping
- Show type of hit (Sprint, Sweep, Crit, Smash, Jab, Charge etc)

## Configuration

Following settings can be configured:

- Toggle Is Sprinting display.
- Toggle Last Pressed Key display.
- Customize text color, background color, and opacity
- Enable or disable mouse button detection
- Toggle hotbar keybind display

## Building

The project uses Stonecutter with one Gradle subproject per supported Minecraft version.

```bash
# Build every version
./gradlew buildAndCollect

# Build a single version (example)
./gradlew :26.4.1:buildAndCollect

# Switch the active version in src/ for IDE development
./gradlew "Set active project to 26.4.1"
```

Built jars are placed in `build/libs/<minecraft-version>/`.

### Self-testing

Client self-tests use Fabric's client gametest framework and are enabled for `1.21.4` and `26.4.1`:

```bash
./gradlew :1.21.4:runClientGameTest
./gradlew :26.4.1:runClientGameTest
```

They create a singleplayer world, exercise pressed-key detection, sprint/sneak state, pitch display, attack detection (hits a zombie), and the config screen (open, dropdown, cancel/done), and store screenshots under `versions/<version>/build/run/clientGameTest/screenshots/`.

### Publishing

To publish every built jar to Modrinth and CurseForge:

```bash
node scripts/publish.mjs --modrinth <MODRINTH_TOKEN> --curseforge <CURSEFORGE_TOKEN>
```

The tokens can also be provided through the `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN` environment variables. Use `--dry-run` to preview, `--only <version>` to publish a single version, and `--type beta|alpha` to change the release channel. GitHub Actions workflow `.github/workflows/publish.yml` runs the same script using repository secrets.
