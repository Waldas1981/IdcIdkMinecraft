# Optimise — technical spec (v1.0.0, Minecraft 26.3)

## Target

| | |
|---|---|
| Minecraft | 26.3 “Wilderness Bound” (stable, Java 25) |
| Loader | Fabric loader ≥ 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Mod version | 1.0.0 |
| Environment | client (`environment: "client"`), entrypoint `dev.optimise.OptimiseMod` |
| Mixins | none |
| Mappings | none — the game ships deobfuscated since 26.1, sources and jar use Mojang names directly |

Source layout follows the Fabric template’s split source sets: shared resources under
`src/main/resources`, all code under `src/client/java`.

## Module map

| Category | Module | Config key | Notes |
|---|---|---|---|
| RENDER | Player ESP | `espPlayers` | quick key `H` |
| RENDER | Hostile ESP | `espHostile` | |
| RENDER | Passive ESP | `espPassive` | |
| RENDER | Item ESP | `espItems` | |
| RENDER | Container ESP | `espContainers` | rescan every 10 ticks, `containerRange` |
| RENDER | Waypoints | `espWaypoints` | |
| RENDER | ESP range | `espRange` | 32/48/64/96 |
| RENDER | Container range | `containerRange` | 16/24/32/48/64 |
| HUD | Info stack | `hudInfo` | XYZ, facing, FPS, ping, mem, clock, biome, speed, nearest WP |
| HUD | Keystrokes + CPS | `hudKeystrokes` | 1 s CPS window |
| HUD | Armour | `hudArmor` | slots 39→36, durability bars |
| HUD | Effects | `hudEffects` | registry name + mm:ss |
| HUD | Stock | `hudStock` | totems / gapples / pearls |
| HUD | Cooldown bar | `hudCooldown` | `getAttackStrengthScale` |
| HUD | Low-health flash | `lowHealthFlash` | below 6 HP |
| PLAYER | Auto tool | `autoTool` | quick key `G`, attack-key gated, best `getDestroySpeed` |
| PLAYER | Auto sprint | `autoSprint` | forward key + food > 6 |
| PLAYER | Auto eat | `autoEat` | hunger ≤ 17, selected slot `instanceof FoodItem` |
| PLAYER | Zoom | `zoomEnabled` | hold `Z` → FOV 30, restores base |
| PLAYER | Fullbright | `fullbright` | gamma → 1.0 (validated cap), restores base |
| PVP | Combo counter | `comboCounter` | strength ≥ 0.9 heuristic, resets on damage/target/10 s |
| PVP | Reach display | `reachDisplay` | eye → last hit location |
| PVP | Target box | `targetBox` | crosshair entity |
| BUILD | Schematic builder | `builder` | quick key `B` |
| BUILD | Placement delay | `builderPacing` | 1/2/3/5/8 ticks |
| BUILD | Waypoint add/remove/clear | — | writes `optimise_waypoints.txt` |
| BUILD | Reload schematic | — | re-reads `optimise_schematic.txt` |
| — | HUD master | `hudEnabled` | quick key `K` |
| — | Dashboard | — | key `#` (SDL scancode 49, physical hash key on UK layouts) |

## HUD rendering

One Fabric HUD element (`HudElementRegistry.attachElementAfter(MISC_OVERLAYS, …)`) draws
every text line, cell and bar with `GuiGraphicsExtractor.fill/drawString`. ESP boxes are
projected in `EspOverlay.project()` from the player’s eye position, yaw/pitch and the
current `options.fov()` value — eight AABB corners are transformed to screen space and an
outline + name/distance label is drawn. This keeps the mod entirely on the HUD layer: no
world-render events, no render pipelines, no mixins.

## Files written

```
config/optimise.properties        all module switches (java.util.Properties)
config/optimise_waypoints.txt     name,x,y,z per line, # comments
config/optimise_schematic.txt     x y z block per line, # comments, first line = name
```

The default schematic (a small cobble hut) is written on first builder start.

## Key bindings

Registered through `KeyMappingHelper.registerKeyMapping` under the category
`key.category.optimise.main` (“Optimise”). The dashboard key is created with
`InputConstants.Type.KEYBOARD` and scancode `49` — SDL’s backslash key, which produces `#`
on UK physical layouts; on other layouts the Controls screen can rebind it like any other
key. Other quick keys use the letter-key constants (`KEY_B`, `KEY_G`, `KEY_H`, `KEY_K`,
`KEY_Z`).

## Offline build notes (how this jar was produced)

The release jar is compiled with the Eclipse batch compiler (ECJ) against a hand-written
stub tree of the exact 26.3/Fabric signatures used, then packaged without remapping —
correct for 26.1+ where the game is deobfuscated. Class files are major version 66 and run
on the Java 25 runtime the game requires. Signature sources: fabric-api 0.170.0+26.3
source (HUD, screen, key-mapping and interaction mixins), the 26.3 example-mod template,
and two real 26.3 mods for camera/FOV/keybind usage.

## Known limitations

- World-space rendering is deliberately avoided; ESP labels clip at the screen edge like
  any HUD element.
- `getLatency()` and `gameMode.useItemOn` follow the signatures fabric’s own mixins target;
  a future game patch that renames them would need a rebuild.
- No voice chat, minimap or map-file reading — those would need server-side data or
  third-party libraries.
