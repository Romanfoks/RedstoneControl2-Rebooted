# Redstone Control 2 — 3.1.0

Logic gates, controllers, displays, cables, sensors, buttons, lamps, and **Gyro** microblock.  
Minecraft **1.21.1**, **NeoForge 21.1.267**, **Java 21**.

## Requires
- **CD4017BE_lib 8.4.0** (compileOnly + runtime)
- **Sable 2.0.7** (runtimeOnly, for sub-level redstone & Gyro construction rotation)
- NeoForge 21.1.267

## Content
### Logic & Arithmetic
- Gates: AND, OR, NOT, NAND, NOR, XOR, Schmitt Trigger, SR Latch
- Math: Sum, Product, Division, Bit Shift, BCD Converter, Comparator, Clamp
- Data: Mux, Splitter, Counter, Item/Fluid Counter, Constant, Increment

### I/O & Transport
- **Cables**: Data, Power, Fluid, Item, Block
- **Ports**: Analog In/Out, Logic In/Out, Power IO, Fluid IO, Item IO, Block IO
- **Controllers**: Frame, Pipe, Block Breaker/Placer, Item Placer

### Sensors & Displays
- Growth, Hardness, Fluid Buffer, Battery
- 7-segment displays, LED, LED Array, Switch, Switch Array, Button

### Gyro Microblock (New in 3.1.0)
- Outputs **pitch** (NORTH), **roll** (EAST), **yaw** (SOUTH) as analog signals
- On Sable sub-levels: reads **whole construction rotation** from center via `SubLevel.logicalPose().orientation()` → Euler YXZ
- Fallback: microblock's own orientation
- Textures in flat `textures/block/part/` (lowercase, MC 1.21.1 compliant)

### Signal Probe
- Reads signal strength, works on Sable sub-levels (try-catch + `world.isClientSide` guard)

## Client-Side Prediction
- Buttons, Switches, Switch Arrays: immediate visual feedback on interact
- LED / LED Array: `refreshRender()` on signal change (`updateInput`) and sync (`readSync`)

## Sable Runtime Guard
All Sable calls wrapped in `ModList.get().isLoaded("sable")` — mod loads without Sable, features activate when present.

## Building
```bash
./gradlew build --no-daemon
```
Output: `build/libs/redstonecontrol2-1.21.1-3.1.0.jar` + sources jar

## Installation
1. Install NeoForge 21.1.267
2. Put `CD4017BE_lib-1.21.1-8.4.0.jar` + `redstonecontrol2-1.21.1-3.1.0.jar` in `mods/`
3. For Sable features: add `sable-neoforge-1.21.1-2.0.7.jar` to `mods/`

## Gradle Dependency (for other mods)
```gradle
repositories {
    maven { url = "https://maven.pkg.github.com/Romanfoks/RedstoneControl2-Rebooted" }
}
dependencies {
    compileOnly fg.deobf("com.cd4017be.rs_ctr2:RedstoneControl2:1.21.1-3.1.0")
}
```

## Links
- Library: [CD4017BE_lib-Rebooted](https://github.com/Romanfoks/CD4017BE_lib-Rebooted)
- Sable: [ryanhcode/Sable](https://github.com/ryanhcode/Sable)