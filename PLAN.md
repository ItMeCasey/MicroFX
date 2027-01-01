# MicroFX

Client-only micro-details: skid dust, redstone sparks, water foam and directional break debris.

- Mod id: `microfx`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
MicroFX is a client-only mod that adds subtle tactile and environmental micro-details. It sends no packets and registers no blocks, items, entities or network channels.

## Content
- `ground_dust`: 1-2 pixel skid puffs when grounded mobs, minecarts, dropped items or the player decelerate sharply, biased opposite the velocity, colored from the block underneath.
- `redstone_sparks`: tiny redstone-red to orange embers on top of repeaters and comparators that toggle rapidly.
- `water_foam`: 1-pixel white foam streaks surging and receding where surface water meets any solid block.
- `directional_debris`: the player's own block-break chips fly away from the camera (look normal and hit face) instead of bursting evenly.
- Each is an independent module behind `ClientMicroEffect`.
- Guide book: none. Recipe viewers: nothing to show (no items or recipes).
- ModJS: optional `MicroFX` script global (events and reads); KubeJS bridge after it.

## How it plays
- Nothing to craft or unlock; effects are on by default and changed in the Config screen. No key bind, command or hint text.
- Minecraft's Particles setting is followed: Decreased halves the caps, Minimal turns MicroFX off.
- Budget: one pre-allocated particle pool, 800 live (hard maximum 4096), 32 new per tick across all modules, no allocation per spawn. Overflow evicts the oldest of the lowest priority (foam, then dust, then sparks). A new particle ranked below everything live is dropped.
- Culling by frustum and distance before any spawn logic: 28 blocks (ground_dust, redstone_sparks, directional_debris), 48 blocks (water_foam).
- Rendering: translucent or cutout quads with clean alpha, safe with Iris and Sodium.
- Config (Barely Core `BarelyCoreConfigs`, client; no custom file code), read through a loader-agnostic `MicroFxConfig` interface:
  - `enabled` true, `maxLiveParticles` 800, `maxSpawnsPerTick` 32
  - `ground_dust`: enabled true, maxDistance 28, intensity 1.0, minDeceleration 0.08
  - `redstone_sparks`: enabled true, maxDistance 28, intensity 1.0, minToggleWindowTicks 6
  - `water_foam`: enabled true, maxDistance 48, intensity 1.0, scanIntervalTicks 10
  - `directional_debris`: enabled true, maxDistance 28, intensity 1.0, velocityBias 0.65
- Mixins only where no loader event exists, each documented.

## First iteration
NeoForge 26.3 with Barely Core, all four modules. Order: core (pool, budget, config interface, culling) with headless tests for eviction order, spawn cap and zero hot-path allocations; then client integration; then graphical verification of visuals, culling and frame-time stability.

## Later
Port after the NeoForge 26.3 build is approved:
- NeoForge, Forge and Fabric: 1.21.1, 26.1.2, 26.2, 26.3, 26.4 (26.4 files also tagged 26.4.1 on CurseForge)
- Forge and Fabric 1.20.1 (the 1.20.1 Forge jar also serves NeoForge 1.20.1)

Core effect modules, culling math and the pool stay loader-agnostic; hooks, render calls, events and config sit behind thin adapters.

### Layout
- `common/`: pure Java and the resources every build ships (lang, icon, textures).
- `version-26/`: the Minecraft-facing client code, mixins and self test every 26.x loader compiles.
- `version-<mc>/`: `VersionCompat`, the few calls that differ on that Minecraft version.
- `<loader>-<mc>/`: entry point, frame, geometry and first-person hand hooks, mod metadata.

## Dependencies
Barely Core (required). Nothing else. No public Java API (`maven_api`: false).

## Look
Subtle but clearly visible in normal play. Small pixel-sized quads. Dust matches the ground block; sparks are glowing red-orange; foam is white.

## Questions asked
- Q: Public or private repository? A: Public.
- Q: Which target first? A: NeoForge 26.3.
- Q: Barely Core for config? A: Yes.
- Q: Which ports later? A: Forge, Fabric and NeoForge 1.21.1, 26.1.2, 26.2, 26.3, 26.4 (also tagged 26.4.1 on CurseForge); Forge and Fabric 1.20.1.
- Q: Does it build on anything besides Barely Core? A: No.
- Q: Public Java API? A: No.
- Q: Guide book? A: No.
- Q: Whose block breaks get directional debris? A: Only yours.
- Q: Does skid dust include the player? A: Yes.
- Q: Follow the vanilla Particles setting? A: Yes.
- Q: How is it turned on and off? A: Config screen only.
- Q: Dust color? A: Match the ground.
- Q: Spark look? A: Redstone red to orange.
- Q: Where does foam show? A: Any still surface water edge.
- Q: What would make it wrong? A: Too noticeable, too faint, any frame-rate cost, or breaking with shaders.
- Q: Module behavior, caps, distances and config keys? A: As listed in the brief (from the request).

## Compatibility (required for the first release)

- [x] BEI, JEI, REI, EMI: adds no items, blocks, fluids or recipes
- [x] SMWTI or Jade: adds no blocks or entities
- [x] ModJS global (client and startup scripts, `docs/scripting.md`), the KubeJS helper bridge (no KubeJS build for 26.3) and item tags; no recipes or drop tables

## Added after the first playtest (2027-01-01)

- `cave_dust`: specks hanging in air with no sky light, sampled at random near the camera (16 blocks).
- `waterfall_mist`: spray at the foot of falling water, found by the foam scan (48 blocks).
- `water_foam` is small flecks washing out and back, not a line. `ground_dust` also puffs while walking, in a paler shade of the ground.

## Settings (2027-01-01)

Every effect has on/off, count, density, speed, smallest and largest size, and range, edited in the Config screen from the mod list. `intensity` was replaced by density.

## Item effects (2027-01-01)

- Particles around items by rarity (uncommon, rare, epic), enchanting letters on enchanted books, and themed effects for fire, soul fire, lava, water, ender, star, totem, redstone, glow, potion, ocean, sculk, amethyst and dragon items.
- Shown on your own hands, other players, mobs and dropped items; not item frames. Each effect has its own settings.
- Positions are worked out from the clock, so nothing is stored or allocated. First person draws in the hand's space (`RenderHandEvent`).
- Vanilla items are listed in `AuraCatalog`, so it works on any server. Item tags `microfx:aura/<name>` add more where a world provides them.
