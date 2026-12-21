# Optimise — technical spec (v1.0.0, Minecraft 26.3)

## Target

| | |
|---|---|
| Minecraft | 26.3 “Wilderness Bound” (stable, Java 25) |
| Loader | Fabric loader ≥ 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Mod version | 1.1.0 |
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
| PLAYER | Auto-totem | `autoTotem` | <10 HP → pulse `keySwapOffhand`, restore selection |
| PVP | Combo counter | `comboCounter` | strength ≥ 0.9 heuristic, resets on damage/target/10 s |
| PVP | Reach display | `reachDisplay` | eye → last hit location |
| PVP | Target box | `targetBox` | crosshair entity |
| TRAPS | Trap armed | `trapEnabled` | quick key `T` |
| TRAPS | Trigger type | `trapType` | 0 player-on-block, 1 pressure plate, 2 approach, 3 I'm-hurt |
| TRAPS | Set trigger / trap block | `trapX..Z`, `leverX..Z` | from crosshair; `Integer.MIN_VALUE` = unset |
| TRAPS | Trigger radius | `trapRadius` | 1–4 (approach = radius × 4) |
| TRAPS | Alert | `trapAlert` | `gui.setOverlayMessage` + `player.sendSystemMessage` |
| TRAPS | Activate block | `trapActivate` | `useItemOn` at configured lever/button/TNT |
| TRAPS | Throw held item | `trapThrow` | auto-face via `setYRot/setXRot`, then `useItem` |
| TRAPS | Cooldown | `trapCooldown` | 1–10 s between firings |
| FARMS | Grinder monitor | `farmMonitor`, `farmX..Z`, `farmRadius` | entity counts in region, 500 ms scan |
| FARMS | Auto bone meal | `autoBoneMeal` | `useItemOn` while holding `Items.BONE_MEAL` |
| FARMS | Auto replant | `autoReplant` | farmland + air above + `*_seeds` in hand |
| FARMS | Auto water MLG | `autoMlg` | fall > 6 (own y-tracking + `onGround()`), bucket swap + place |
| WORLD | Looking-at info | `worldLookingAt` | `BuiltInRegistries.BLOCK.getKey` + block pos |
| WORLD | Day counter | `worldDayCounter` | dayTime math, sunset in m:ss |
| WORLD | Mob density | `worldMobDensity` | hostile/passive within 32, 10-tick refresh |
| BUILD | Schematic builder | `builder` | quick key `B` |
| BUILD | Placement delay | `builderPacing` | 1/2/3/5/8 ticks |
| BUILD | Waypoint add/remove/clear | — | writes `optimise_waypoints.txt` |
| BUILD | Reload schematic | — | re-reads `optimise_schematic.txt` |
| — | HUD master | `hudEnabled` | quick key `K` |
| — | Dashboard | — | key `#` (SDL scancode 49, physical hash key on UK layouts) |
| — | Trap quick key | — | key `T` arms/disarms |

## HUD rendering

One Fabric HUD element (`HudElementRegistry.attachElementAfter(MISC_OVERLAYS, …)`) draws
every text line, cell and bar with `GuiGraphicsExtractor.fill/drawString`. ESP boxes are
projected in `EspOverlay.project()` from the player’s eye position, yaw/pitch and the
current `options.fov()` value — eight AABB corners are transformed to screen space and an
outline + name/distance label is drawn. This keeps the mod entirely on the HUD layer: no
world-render events, no render pipelines, no mixins.

## Files written

```
config/optimise.properties        all module switches + trap/grinder positions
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

## Trap engine

`Traps.tick` runs every client tick: evaluate the configured trigger against live client
state (player AABBs from `entitiesForRendering`, `BlockStateProperties.POWERED` on a
watched plate, own damage timestamps from `Features`), and on a positive hit — after the
cooldown — fire the enabled actions. Alert uses the actionbar + chat, activation is one
`useItemOn` against the stored block, throw rotates the local player toward the trigger
with plain `setYRot/setXRot` and calls `useItem`. Everything is a normal client action.

## Farm engine

`Farms.tick` owns the region monitor (500 ms), the 10-tick nearby-density scan, bonemeal
and replant (both 10-tick gated `useItemOn` on the current hit result), and the MLG: fall
distance is computed from the player's own Y while `onGround()` tracks the last landing,
so no fall-distance API is needed. The bucket swap uses `Inventory.setSelectedSlot` with a
12-tick restore timer.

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
