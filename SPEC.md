# Optimise - specification

Version 0.1.0 · target: Minecraft 1.20.1, Fabric Loader ≥ 0.15.11, Fabric API,
Java 17. Client-side only (`environment: client`), no server component.

## 1. Player ESP (`H`)

**Goal.** Make other players inside `espRange` blocks visible through terrain.

- Hook: `WorldRenderEvents.AFTER_ENTITIES`.
- Target set: all entities in a cube of `espRange` around the player
  (`World.getOtherEntities`), filtered to `PlayerEntity`, self excluded.
- Geometry: axis-aligned box grown by 0.05 blocks around each target
  (`getX/Y/Z`, `getWidth`, `getHeight`), translated by the render camera
  position, drawn as 12 edges with `VertexFormat.DrawMode.DEBUG_LINES` and
  `VertexFormats.POSITION_COLOR`.
- Through-wall behaviour: the depth test is queried with `glIsEnabled`,
  disabled for the duration of the draw and restored to its previous value;
  `RenderSystem.depthMask(false)` while drawing, restored after. The shader is
  `GameRenderer::getPositionColorProgram`.
- Colour: `espColour` (RGB hex, alpha fixed at 255).
- Initial state from config key `esp`, then toggled with `H`.

## 2. Auto-builder (`B`)

**Goal.** Place the blocks of a schematic file automatically, without aiming.

- Schematic: `config/optimise_schematic.txt`, `x y z` per line relative to the
  anchor, `#` comments, blank lines ignored, whitespace or comma separated.
  Optional 4th token (block id) is parsed but unused - material comes from the
  hotbar. Missing/empty file falls back to one block at the origin.
- First run writes a sample hut: 5x5 floor at y=0, two-high perimeter walls with
  a one-wide doorway on the north side.
- Anchor: block directly under the player's feet, captured when `B` starts a
  build. Targets are absolute positions, sorted by layer (bottom first), then by
  horizontal distance from the anchor.
- Placement loop (runs on `ClientTickEvents.END_CLIENT_TICK`):
  1. drop targets that are no longer air;
  2. pick a hotbar slot that has blocks (prefer the current slot);
  3. take the first remaining target that is within 4.0 blocks of the eye point
     (player eye approximated at `getY() + 1.62`) and has a solid neighbour:
     below first, otherwise the closest horizontal non-air neighbour;
  4. fabricate a `BlockHitResult` on the shared face and call
     `interactionManager.interactBlock`, then swing;
  5. wait `builderPacing` ticks and repeat.
- Failure handling: a target that is still air after 3 attempts is blacklisted
  for the session; 10 consecutive passes with nothing to place stop the build
  (`status` shows `stuck`); an empty hotbar pauses the build with a status
  message. Finishing sets status `done`.
- Status line is shown by the PvP HUD while a build is active.

## 3. PvP HUD (`K`)

**Goal.** Always-on overlay with the numbers you check mid-fight.

- Hook: `HudRenderCallback.EVENT`.
- Top-left column (10 px lines): header, FPS (`MinecraftClient.getCurrentFps`),
  `XYZ` with one decimal, LMB/RMB CPS (clicks in the last 1000 ms, sampled on
  the end-client-tick edge of `attackKey` / `useKey`), attack cooldown bar
  (`PlayerEntity.getAttackCooldownProgress`, drawn only while < 1.0), builder
  status while a build is running.
- Keystrokes, bottom-left: W / A S D squares plus wider LMB / RMB squares,
  14 px cells with 2 px gaps, pressed keys highlighted, labels centred by a
  6 px-per-character estimate. Key state comes from
  `GameOptions.forwardKey` etc. via `KeyBinding.isPressed`.
- Colours: `hudColour` for text, fixed highlight colours for keys/bar.
- Initial state from config key `hud`, toggled with `K`.

## 4. Auto-tool (`G`)

**Goal.** Always mine with the best tool in the hotbar.

- Runs on the end-client-tick event, only while
  `ClientPlayerInteractionManager.isBreakingBlock()` is true and the crosshair
  target is a block.
- Scores all 9 hotbar slots with `ItemStack.getMiningSpeedMultiplier(state)`
  (empty stacks score 0), switches `PlayerInventory.selectedSlot` only when a
  strictly better slot exists - so holding the current tool never flaps.
- Initial state from config key `autoTool`, toggled with `G`.

## 5. Configuration

`config/optimise.properties`, created with defaults on first run:

| Key | Default | Meaning |
| --- | --- | --- |
| `esp` | `true` | ESP starts on |
| `hud` | `true` | HUD starts on |
| `autoTool` | `true` | auto-tool starts on |
| `espColour` | `FF4040` | box colour, RGB hex |
| `espRange` | `64` | ESP scan radius, blocks |
| `hudColour` | `FFFFFF` | HUD text colour, RGB hex |
| `builderPacing` | `3` | ticks between placements (min 1) |

## 6. Keybinds

Registered through `KeyBindingHelper`, category `category.optimise`
(translated in `assets/optimise/lang/en_us.json`):

| Key | Translation key | Action |
| --- | --- | --- |
| `H` | `key.optimise.esp` | toggle ESP |
| `B` | `key.optimise.builder` | start/stop auto-builder |
| `K` | `key.optimise.hud` | toggle HUD |
| `G` | `key.optimise.tool` | toggle auto-tool |

All four are rebindable in the normal Controls screen.

## 7. Non-goals (for 0.1.0)

- No mixins, no server-side code, no commands.
- No per-block materials in schematics yet (4th column reserved).
- No config screen - the properties file is enough for now.
- No raycast-based ESP occlusion sorting; boxes are drawn in list order.
