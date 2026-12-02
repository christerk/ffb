# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Move the client toward a game-style layout model where the pitch is treated as the world and the Swing GUI is laid out around it. The layout responds to the current client content size, computes the available pitch viewport, and uses a central pitch viewport to convert between pitch/world coordinates and client-content coordinates.

The requested direction is:

- One GUI percentage and the current viewport determine the effective GUI scale. Changing the percentage keeps the window size.
- The pitch/world is fitted into the available pitch area while preserving aspect ratio.
- Rendering, input, animation, sketches, and setup drag/drop use the same viewport-derived coordinate model.
- Fullscreen should eventually run the same layout pass as normal resizing.

## Current Status

The viewport-based windowed layout is implemented on `viewport-layout`. All four windowed layouts use the shared pitch transform introduced in Phase 14. Work continues on how components use extra space inside their assigned bounds. Fullscreen remains future work.

Phase 12 completed in this branch:

- remove fixed/dynamic layout recipe duplication
- stop using a temporary layout result as a measurement source
- make startup and resize use the same layout path
- use one proportional pitch fit that returns the fitted dimensions and exact scale
- keep GUI/world separation clear enough for future resize policy work

## Scale Concepts

The layout must distinguish configured scale from runtime resize behavior.

- The GUI setting ranges from 25% to 100%. The effective GUI scale is that percentage times the smaller of the viewport width and height ratios to the selected layout's reference content size. A large viewport can therefore produce an effective scale above 100%.
- Pitch scale comes from the proportional fit within the available pitch area and includes the selected layout's reference pitch multiplier through `PitchViewport`. There is one user-facing GUI control.
- Dugout icons use the runtime GUI scale with the layout's dugout multiplier. Wide retains its existing multiplier.
- Menu scaling uses the root pane, which includes the menu bar. Game layout uses the desktop area remaining after the menu is laid out, so a menu height change only triggers a game relayout.

## Current Architecture

The current implementation is organized around these boundaries:

```text
LayoutSettings / Component
  -> configured component dimensions

ClientLayoutCalculator
  -> resolves reference dimensions and effective GUI scale, then assembles the result

LayoutAreas
  -> reserves GUI space, fits the pitch, and places the component rectangles

PitchViewport
  -> owns pitch bounds and pitch/world coordinate conversion

ClientLayoutResult
  -> carries runtime bounds and pitch scale for one layout pass

ClientLayoutPanel
  -> applies calculated bounds to Swing components

UserInterface
  -> orchestrates resize, layout calculation, viewport updates, and repaint
```

The viewport exposes `worldToLocalTransform()` for drawing, along with coordinate conversions such as `worldToScreen(...)`, `screenToWorld(...)`, `toLocal(...)`, and `toFieldCoordinate(...)`.

## Current Runtime Flow

The intended runtime flow is one-way:

```text
settings + current content size
  -> configured component dimensions
  -> major layout areas
  -> pitch fit
  -> final panel placement
  -> ClientLayoutResult
  -> PitchViewport + Swing component bounds
```

Rules:

- Runtime layout results must not mutate settings.
- Viewports must not make layout decisions.
- Components must not infer runtime layout from preferred sizes.
- Exact pitch scale must be produced by pitch fitting, not reverse-engineered from rounded pitch bounds.

## Phase 1: Centralize Pitch Transform

Status: Done.

Implemented as `PitchViewport`.

The viewport centralizes field-local mapping, pitch/world coordinate conversion, orientation handling, direction remapping, runtime pitch bounds, and effective pitch scale.

## Phase 2: Add Mapping Tests

Status: Done / partial.

Focused tests exist for viewport and coordinate behavior. More regression coverage can be added as rough edges are found, but this phase is no longer blocking the layout work.

## Phase 3: Route Input Through The Viewport

Status: Done.

`CoordinateConverter` delegates to `PitchViewport`.

## Phase 4: Route Common Rendering Through The Viewport

Status: Done / partial.

Rendering code has been moved toward `PitchViewport` and `PitchDimensionProvider` now delegates effective pitch scale to the viewport. Some rendering code still uses local helper methods and rounded square-size behavior. Fractional square boundaries are handled later.

## Phase 5: Introduce A Layout Result

Status: Done.

`ClientLayoutResult` now represents the output of one runtime layout pass. It carries content size, pitch bounds, GUI component bounds, and pitch scale.

`runtimeGuiScale()` carries the base scale for GUI components and dugout icons. The dugout dimension provider applies the selected layout's multiplier.

## Phase 6: Make UserInterface Use The Layout Panel

Status: Done.

`ClientLayoutPanel` owns applying calculated bounds to Swing components. `UserInterface` orchestrates component initialization, layout calculation, viewport updates, and repaint.

## Phase 7: Promote Local Mapping To Viewport Transforms

Status: Done / partial.

`PitchViewport` exposes `worldToScreen(...)` and `screenToWorld(...)` for client-content coordinates. It also keeps local mapping methods for rendering code that still works inside the field component or field layer buffers.

## Phase 8: Handle Setup Drag/Drop Coordinate Mapping

Status: Done / partial.

`ReserveBoxViewport` and `SetupDragHitTester` separate reserve/box hit testing from pitch/world mapping. This keeps setup drag behavior out of `PitchViewport`.

## Phase 9: Split GUI Scale From Pitch Scale

Status: Done / partial.

`LayoutSettings` holds the selected layout and GUI percentage. The layout result carries the runtime pitch fit and GUI scale, and the dimension providers apply the pitch and dugout multipliers for the selected layout.

## Phase 10: Make The Window Resizable

Status: Done.

The frame is resizable and resize events recompute the layout result, update the pitch viewport, update component bounds, and redraw the field.

## Phase 11: Fit Pitch To Available Space

Status: Done / being refined.

Dynamic pitch fitting exists. The pitch fit produces both:

- integer pitch bounds
- exact runtime pitch scale

The current placement of the fitted pitch and surrounding panels is documented in Phase 15.

## Phase 12: Normalize Layout Data Flow

Status: Done.

The goal of this phase is to make fixed startup layout and dynamic resize layout the same calculation.

Important design point:

```text
There should not be separate fixed and dynamic rectangle recipes.
```

The default window uses the layout's reference content size as the starting viewport for the same calculation.

Implemented flow:

```text
LayoutSettings + available content size
  -> resolve component dimensions
  -> LayoutAreas.arrange(...)
  -> fit pitch into pitch area
  -> place GUI panels
  -> ClientLayoutResult
```

`ClientLayoutCalculator` reads the reference dimensions, computes the effective scale, and assembles the final result. `LayoutAreas` owns each arrangement, including the pitch fit and score, log, and chat placement. The shared pitch fitter returns dimensions and exact scale. Each arrangement decides where to place the result.

## Phase 13: Add Configurable Resize Scaling Policy

Status: Superseded by Phase 15.

This phase introduced separate overall and GUI scale controls and scaled the composition on window resize. Phase 15 replaced overall scale with independent window sizing and retained one GUI percentage.

## Phase 14: Consistent Pitch Geometry

Status: Done.

The goal is consistent pitch artwork, overlays, clearing and input at continuous scales. Equal whole-pixel square sizes are not a requirement. Adjacent squares can cover different numbers of pixels while remaining equal in world coordinates.

`PitchViewport` supplies one world-to-field transform, using 30 world units per square, and inverse mapping for input. The playable grid is centered inside the field allowance, with the exact scale supplied by the layout calculation. The source artwork's one-unit border surrounds that same grid.

Keep the existing display-sized layer buffers and compositor. Square geometry is transformed at drawing time. Fills and clears use the same non-antialiased shape path; screen-facing decorations retain pixel insets, and sprites retain their existing cached scale and upright orientation. Repaint rectangles enclose the transformed geometry; their integer rounding must not be reused to determine fill coverage. Normal input and setup dragging share the viewport inverse, testing pixel centers and excluding the decorative border.

Validation covers all four layouts at fractional scales, including adjacent fills, clearing, artwork alignment, input boundaries and setup dragging. The client was visually checked and the project passed `mvn clean install`.

## Phase 15: Viewport-Based Windowed Layout

Status: Implemented, with component expansion and visual validation in progress.

### Window sizing and GUI scale

- The GUI slider runs from 25% to 100% and previews the layout at the current window size.
- Dragging the window or using the grow, shrink, and reset bindings changes the available viewport. The layout recalculates the GUI and pitch from that space.
- The client saves the GUI percentage and normal window size. Startup restores the saved size within the usable screen bounds and falls back to the reference content size when no valid size was saved.
- The desktop and menu resize paths use separate size inputs. A menu height change can trigger a game relayout without restarting menu scaling.

### Current placement

| Layout | Pitch, sidebar, and information areas |
| --- | --- |
| Landscape and Wide | The pitch is centered horizontally. The sidebars sit against it and share the bottom edge of the score/log/chat group. The score starts immediately below the pitch. Log and chat split the center column beneath the score. The group can leave unused space outside it in a wide or tall viewport. |
| Portrait | The pitch and sidebars form a centered row whose height accommodates both the pitch and the sidebar contents. The information area sits below that row and uses the same outer width. |
| Square | The pitch and sidebars sit beside the information column in a centered group. Both sidebars and the information column use the fitted pitch height. Log and chat divide the height around the score. Square uses the same rounded GUI widths for pitch fitting and placement. |

Log and chat use Swing text panes and scroll panes. Additional space changes how much text is visible and where lines wrap. Fonts and controls still use the effective GUI scale.

### Sidebar expansion

`SideBarComponent` keeps its vertical `BoxLayout`. The reserve/KO/casualty box or player details and tabs stay together at the top. Vertical glue between the tabs and turn/dice/status gives excess height to that interval, with resources following the status controls.

The sidebar sections currently round their scaled heights independently. At some window sizes, including GUI 100%, the glue turns the spare pixels into a thin line below the tabs. A section-sizing fix should keep the image bounds and hit targets aligned.

The reserve box stays at the top of its rail and retains its slot geometry. Its rendering and setup drag/drop use the same scaled slot measurements. Validate both sidebar states and the Wide dugout multiplier in the desktop client.

### Remaining work and validation

1. Decide how turn information, scores, weather, and other indicators use extra score-row width. The current implementation draws the legacy background across the assigned width, which stretches it. Preserve the legacy appearance at its natural width when designing the expanded row.
2. Resolve the sidebar rounding line and decide how to cover the flexible area once the geometry is verified.
3. Check all four layouts at 100% and smaller GUI settings, including wide, tall, and minimum-sized windows. Check maximize and restore, both sidebar states, setup drag/drop, status and resources, log/chat scrolling, and replay controls.
4. Use Christer's annotated screenshot and `../scale-example.mp4` as references for how surrounding GUI areas use space. The current implementation computes a single effective GUI scale from the limiting viewport dimension. Evaluate any independent width and height allocation policies separately from the pitch fit.

Defer change list entries until the target release is known and the behavior is finalized.

## Phase 16: Fullscreen

Status: Future.

Fullscreen should use the same viewport-based layout principles and shared pitch transform. Switching display mode, determining available screen bounds and restoring the windowed state remain window-management work.

A promising direction is to offer horizontal and vertical pitch choices and arrange the GUI around the selected orientation and screen space. The exact arrangements, whether GUI size is shared with windowed mode, and how panels adapt to different screen shapes remain open. Fullscreen may eventually accommodate additional components; do not assume existing panels must consume all spare space.
