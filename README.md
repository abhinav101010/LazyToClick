# LazyToClick

A lightweight client-side Fabric mod for **Minecraft Java Edition 1.21.1**.

It does one thing: when a slot is visibly highlighted green in an open chest, barrel, or other handled inventory screen, it sends one normal left-click to that exact slot.

## What it does

- Watches the actual green highlight rendered by other mods (NotEnoughFakepixel-style overlays draw a 16×16 green rectangle).
- Maps the highlight to the exact slot in the currently open `HandledScreen`.
- Clicks once per newly appearing highlight using Minecraft's native interaction API:

  `interactionManager.clickSlot(syncId, slotId, 0, SlotActionType.PICKUP, player)`

- Waits for the configured delay, then uses fresh detection data only.
- Does nothing when no green highlight is visible.

## What it does not do

- No puzzle solvers.
- No item identification or target lists.
- No manual slot selection.
- No Prevent Missclicks.
- No framebuffer reads, raw OpenGL, or backend assumptions.
- No custom overlays or tooltip changes.
- No physical mouse automation.

## Detection approach

The detector observes `DrawContext` rectangle operations through a small Mixin. This is the same backend-independent operation used to draw slot overlays on modern Fabric; on VulkanMod/Not Enough Vulkan there is no GL readback and no capability check.

Highlight rectangles are matched against the real slot rectangles of the open screen, using the screen's own origin and slot positions. No hardcoded GUI coordinates are used, so GUI scale and resolution do not affect mapping.

## Selection rules

- One target per detection cycle.
- Multiple highlighted columns: the leftmost column wins.
- Multiple highlights in that column: the topmost slot wins.
- An unchanged highlight that was already clicked is ignored.
- If the highlight disappears or moves, the old target is discarded immediately.

## Configuration

Config file: `config/lazytoclick.json`

Only three settings are stored:

```json
{
  "enabled": true,
  "delay": 2,
  "delayUnit": "TICKS"
}
```

- `enabled`: `true` or `false` (default `true`).
- `delay`: `1`–`100` (default `2`).
- `delayUnit`: `"TICKS"` or `"MILLISECONDS"` (default `"TICKS"`).

The delay is the minimum time between automatic clicks. Missing fields are created with defaults.

## Debug logging

Debug logging is off by default. Enable it with the JVM argument:

```text
-Dlazytoclick.debug=true
```

Debug logs include screen type, detected slot count, slot IDs and positions, selected target, click dispatch, skip reasons, and time until the next allowed click.

## Architecture

```text
GreenHighlightDetector   Detects currently visible green slot overlays.
HighlightSelector        Chooses one eligible target from current detections.
AutoClickController      Applies delay, clicks once, and handles reset/stop behavior.
```

Rendering observation is isolated in `DrawContextMixin`; the only other Mixin exposes the `HandledScreen` origin.

## Build

```bash
./gradlew clean build
```

Output:

```text
build/libs/lazytoclick-1.0.0.jar
```

## In-game verification

Compilation only proves the code builds. To confirm real clicks, launch a 1.21.1 Fabric client with the mod installed, open a container that receives a green slot highlight, and enable debug logging. A correct run logs a `CLICK DISPATCHED` line with the highlighted slot ID, and the highlighted slot is picked up once.

If no green highlight is visible, there must be no click log and no inventory change.
