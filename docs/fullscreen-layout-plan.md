# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Move the client toward a game-style layout model where the pitch is treated as the world and the Swing GUI is laid out around it. The layout responds to the current client content size, computes the available pitch viewport, and uses a central pitch viewport to convert between pitch/world coordinates and client-content coordinates.

The requested direction is:

- One GUI percentage and the current viewport determine the effective GUI scale. Changing the percentage keeps the window size.
- The pitch/world is fitted into the available pitch area while preserving aspect ratio.
- Rendering, input, animation, sketches, and setup drag/drop use the same viewport-derived coordinate model.
- Fullscreen should eventually run the same layout pass as normal resizing.

## Current Status

Phase 15 is complete on `viewport-layout` (checkpoint `67f1aa249`, 2026-12-02). All four windowed layouts use the shared pitch transform introduced in Phase 14 and the same viewport-based calculation for startup and resizing.

The layout-specific geometry is now implemented by `LandscapeLayout`, `PortraitLayout`, and `SquareLayout`, with shared calculations in the abstract `LayoutAreas` class. Wide currently reuses `LandscapeLayout` with its own reference component dimensions. The old `ClientLayoutCalculator` has been removed.

The client module passed all 122 tests after the final Landscape reference geometry correction. Portrait and Landscape were visually checked following their reference geometry changes; Square was checked with both resize policies and required no corresponding change. This closes the windowed geometry phase, not the final visual and release validation of the entire client.

Phase 16 (dialog layout and lifecycle) is next. Fullscreen, Wide redesign, settings exposure and persistence, and final visual polish remain separate phases.

## Scale Concepts

The layout must distinguish configured scale from runtime resize behavior.

- The GUI setting ranges from 25% to 100%. The effective GUI scale is that percentage times the smaller of the viewport width and height ratios to the selected layout's reference content size. A large viewport can therefore produce an effective scale above 100%. Reference content dimensions can depend on the GUI preference and divider policy; they are not always the original 100% GUI dimensions.
- Viewport scale is `min(contentWidth / referenceWidth, contentHeight / referenceHeight)`. Reference dimensions describe the layout at viewport scale 1. Keep fractional calculations until component bounds must be converted to pixels.
- Pitch scale comes from the proportional fit within the available pitch area and includes the selected layout's reference pitch multiplier through `PitchViewport`. There is one user-facing GUI control.
- Dugout icons use the runtime GUI scale with the layout's dugout multiplier. Wide retains its existing multiplier.
- Menu scaling uses the root pane, which includes the menu bar. Game layout uses the desktop area remaining after the menu is laid out, so a menu height change only triggers a game relayout.

## Current Architecture

The current implementation is organized around these boundaries:

```text
LayoutSettings / Component
  -> configured component dimensions

LayoutAreas (abstract)
  -> selects the implementation, resolves reference component dimensions,
     computes viewport/GUI scales, fits the pitch, and provides content sizing

LandscapeLayout / PortraitLayout / SquareLayout
  -> own their reference geometry, arrangements, and resizing constraints
  -> LandscapeLayout also handles divider adjustments; Wide reuses it for now

PitchViewport
  -> owns pitch bounds and pitch/world coordinate conversion

ClientLayoutResult
  -> carries content/layout bounds, component rectangles, divider bounds,
     and viewport, pitch, and runtime GUI scales for one layout pass

ClientLayoutPanel
  -> applies calculated bounds to Swing components

UserInterface
  -> orchestrates resize, layout calculation, viewport updates, and repaint
  -> applies divider settings and window sizing changes

WindowSizing
  -> handles window size encoding, restoration, growth, shrinkage, and constraints
```

The viewport exposes `worldToLocalTransform()` for drawing, along with coordinate conversions such as `worldToScreen(...)`, `screenToWorld(...)`, `toLocal(...)`, and `toFieldCoordinate(...)`.

## Current Runtime Flow

The intended runtime flow is one-way:

```text
settings + current content size
  -> LayoutAreas.forSettings(settings).calculate(contentSize)
  -> layout-specific reference content size
  -> viewport scale and effective GUI scale
  -> layout-specific available area and GUI reservations
  -> shared pitch fit
  -> final panel placement
  -> ClientLayoutResult
  -> PitchViewport + Swing component bounds
```

Rules:

- Runtime layout calculations must not mutate settings. Divider adjustment returns a proposed scale and viewport width; `UserInterface` applies the settings and window changes.
- Each layout owns its geometry and resizing policies. New layouts should not require changes to the mathematics of existing layout implementations.
- The reference geometry must reflect the chosen policy where necessary, so proportional scaling does not reserve avoidable lateral space. Spare space due to viewport aspect ratio or an active fitting constraint is legitimate.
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

Rendering code has been moved toward `PitchViewport` and `PitchDimensionProvider` now delegates effective pitch scale to the viewport. Some rendering code still uses local helper methods. Consistent fractional square boundaries were addressed in Phase 14.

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

Status: Done.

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
  -> LayoutAreas.forSettings(settings).calculate(availableSize)
  -> resolve reference geometry and scales
  -> layout-specific arrange(...)
  -> fit pitch into pitch area
  -> place GUI panels
  -> ClientLayoutResult
```

The original calculator/arrangement split was superseded in Phase 15. `LayoutAreas` now owns the common calculation flow and each concrete layout defines its reference geometry and returns the final `ClientLayoutResult`. The shared pitch fitter returns dimensions and exact scale. Each arrangement decides where to place the result. Startup and resizing use `UserInterface.applyClientLayout(...)`.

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

Status: Done.

### Window sizing and GUI scale

- The GUI slider runs from 25% to 100% and previews the layout at the current window size.
- Dragging the window or using the grow, shrink, and reset bindings changes the available viewport. The layout recalculates the GUI and pitch from that space.
- The client saves the GUI percentage and normal window size. Startup restores the saved size within the usable screen bounds and falls back to the reference content size when no valid size was saved.
- The desktop and menu resize paths use separate size inputs. A menu height change can trigger a game relayout without restarting menu scaling.
- Minimum content dimensions are currently half the reference dimensions, subject to window and usable screen constraints. Default content dimensions round the reference dimensions up to whole pixels.

### Layout architecture and placement

The former `ClientLayoutCalculator` and intermediate `LayoutAreas` rectangle holder have been consolidated into the abstract `LayoutAreas` class and three layout-specific implementations. Common scaling, pitch fitting, and content sizing remain shared. Reference geometry, arrangement, and resize constraints belong to the individual layouts.

| Layout             | Pitch, sidebar, and information areas                                                                                                                                                                                                                                                                                                                                                                                   |
| ------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Landscape and Wide | The pitch is centered horizontally. The sidebars sit against it and share the bottom edge of the score/log/chat group. The score starts immediately below the pitch. Log and chat split the center column beneath the score and fill the remaining height. A divider adjusts the pitch height and corresponding layout width. Wide uses the Landscape implementation with Wide reference dimensions until its redesign. |
| Portrait           | The pitch and sidebars form a centered row with the sidebars matching the fitted pitch height. The score uses the full row width, and log and chat fill the remaining height beneath it.                                                                                                                                                                                                                                |
| Square             | The pitch and sidebars sit beside the information column. Both sidebars and the information column use the fitted pitch height. Log and chat divide the height around the score. The information column consumes the remaining allocated width. GUI reservations retain fractional precision before pixel placement.                                                                                                    |

Log and chat use Swing text panes and scroll panes. Additional space changes how much text is visible and where lines wrap. Fonts and controls still use the effective GUI scale.

### Divider and resize policies

Landscape and Wide support a draggable divider between the pitch and score. Dragging changes the pitch size, subject to minimum divider scale, minimum log/chat height, and the maximum usable viewport width. In a normal window the width may be adjusted; in a maximized window the available width constrains the drag. The adjustment aims to keep viewport and GUI scales stable while dragging.

Divider scales are stored independently per layout in `LayoutSettings` using an `EnumMap`. A null scale selects the automatic arrangement. In manual mode, `preservePitchSize` controls whether changing the GUI preference preserves the desired pitch size or allows the pitch to use the space released by smaller GUI components. Actual pitch size remains subject to viewport and height constraints.

Portrait and Square each support two resizing policies:

- Proportional: use the centered, scaled reference layout bounds.
- Flexible: use the full available content rectangle for arrangement, while retaining the same reference-based viewport scaling.

`preservePitchSize`, `flexiblePortraitResize`, and `flexibleSquareResize` currently default to false and are internal settings. User-facing controls and persistence are deferred to Phase 18.

### Reference geometry and pixel rounding

Reference dimensions must describe the intended layout at viewport scale 1 for the selected resize policy. The viewport scale is still calculated using the smaller of the width and height ratios; the correction belongs in the layout-specific reference geometry rather than in the shared scale calculation.

For Portrait, let `g` be the configured GUI preference, `P_w` and `P_h` the reference pitch dimensions, `S_w` and `S_h` the sidebar dimensions, and `B_h` the reference bottom information height (score + the larger log/chat height + borders). The current reference equations are:

```text
H_ref = max(P_h, S_h) + B_h
W_ref = (H_ref - B_h * g) * P_w / P_h + 2 * S_w * g
```

The reference height remains the anchor while the reference width accounts for the GUI preference. This avoids scaling down prematurely when narrowing a window at reduced GUI scale.

For manual Landscape/Wide, let `d` be the divider scale. The reference width is `d * P_w + referenceRails`, where `referenceRails` is `2 * S_w * g` with pitch preservation enabled and `2 * S_w` otherwise. The reference height remains unchanged. Arrangement always reserves the actual scaled sidebar widths. Divider adjustment uses the same reference rails when solving for the new divider scale. Automatic Landscape/Wide keeps its original reference dimensions.

Square did not exhibit the same lateral spacing issue in visual checks and retains its existing reference geometry.

Pixel rounding is handled at placement, with the log/chat split using the remaining pixels. Reference dimensions and pitch fitting retain fractional precision. The final sidebar section absorbs the remainder from independently rounded section heights to avoid cumulative rounding gaps.

### Sidebar and score expansion

`SideBarComponent` keeps its vertical `BoxLayout`. The reserve/KO/casualty box or player details and tabs stay together at the top. Vertical glue between the tabs and turn/dice/status gives excess height to that interval, with resources following the status controls.

`ResourceComponent` uses the sidebar height rounding remainder for its allocated height. Custom-color sidebar backgrounds are painted across the component. The reserve box retains its slot geometry; rendering and setup drag/drop use the same scaled slot measurements.

`ScoreBarComponent` uses its actual allocated dimensions for the backing image. Scores and other indicators are positioned relative to the available width using left, center, and right anchors with scaled offsets, including the separate Square arrangement. The final artwork and refinement of indicator placement are deferred to Phase 19.

### Validation and closure

The final Phase 15 checkpoint is `67f1aa249`. The complete client module test suite passed (122 tests, no failures). Tests cover the reference sizes, component placement, viewport and GUI scaling, input and setup drag mapping, fractional rendering, divider constraints and preservation policies, flexible resize policies, and window sizing. The former calculator tests and its other test consumers now use `LayoutAreas`.

The layout-specific refactor was verified separately from the two reference geometry fixes. The lateral spacing problem was reproduced before the refactor. Portrait and manual Landscape reference geometry were corrected in separate commits; both policies were visually tested, and Square required no change. Full release-level validation across game states and screen configurations remains in Phase 19.

Known dialog resizing, positioning, and lifecycle issues were deliberately deferred to Phase 16. No further windowed geometry refactor is planned unless a concrete defect is found.

## Phase 16: Dialog Layout And Lifecycle

Status: Next.

Dialogs currently do not reliably resize or reposition when the effective GUI scale, available viewport, or selected layout changes. A layout change can also recreate dialogs, and duplicate login dialogs have been observed. The existing dialog restoration path was retained after an attempted removal was reverted; its responsibilities need to be understood before changing it.

Review `UserInterface`, `DialogManager`, dialog handlers, dialog positioning and sizing, and client-state reinitialization as one lifecycle. Distinguish a geometry update from a change in the active dialog or game state. Resizing a window or changing GUI scale should not itself be treated as a new game-state transition.

- Determine how open dialogs should respond to runtime GUI scale changes, including changes caused by window resizing.
- Define positioning relative to the current layout/viewport and keep dialogs within the visible client area, including smaller windows.
- Preserve the active dialog's contents, selections, interaction state, focus, and keyboard behavior when updating its geometry.
- Investigate duplicate login dialogs and other unnecessary recreation during layout changes. Review the existing dialog restoration and client-state reinitialization flow before removing or replacing it.
- Validate dialogs across layout switches, GUI scale previews, normal resize, maximize/restore, replay and active game states. Preserve dialog completion, action handling and modal behavior.

The exact update mechanism, placement policy, and division of responsibilities are to be agreed after inspecting the dialog implementation. Do not assume that every dialog can be handled identically or that recreating it is safe.

## Phase 17: Fullscreen And Wide Redesign

Status: Future.

Fullscreen should use the same viewport-based layout principles and shared pitch transform. Switching display mode, determining available screen bounds and restoring the windowed state remain window-management work.

A promising direction is to offer horizontal and vertical pitch choices and arrange the GUI around the selected orientation and screen space. The exact arrangements, whether GUI size is shared with windowed mode, and how panels adapt to different screen shapes remain open. Fullscreen may eventually accommodate additional components; do not assume existing panels must consume all spare space.

- Define fullscreen entry, exit, and restoration of the previous windowed state and geometry.
- Define fullscreen arrangements and how they use the available screen area. Consider standard 16:9, ultrawide, and other monitor aspect ratios and resolutions.
- Decide how the existing layouts and fullscreen orientation choices relate to each other, including GUI scaling and divider behavior.
- Redesign Wide as an independent layout rather than continuing to reuse the Landscape arrangement. Retain the existing Wide implementation until the replacement behavior is agreed and verified.
- Use the existing `LayoutAreas` calculation flow and extend it with layout-specific implementations where appropriate. Avoid a separate fullscreen rendering or input coordinate system.
- Verify dialog behavior, input, pitch transforms, setup dragging, and rendering when entering, leaving, or changing fullscreen layouts.

## Phase 18: Settings And Persistence

Status: Future.

Finalize the user-facing settings after the windowed and fullscreen layout policies are established. Existing GUI percentage and normal window size persistence should remain compatible with the new options.

- Expose the pitch preservation policy and flexible Portrait and Square resizing policies where appropriate in the settings menu.
- Decide how to persist and reset divider preferences independently for each layout, rather than only keeping them in the current `LayoutSettings` instance.
- Define persistence of fullscreen preferences, layout choices, and window geometry, including restoration across sessions and changes in available screen size.
- Decide whether to offer layout presets and what a reset restores. Keep the controls understandable and avoid exposing unnecessary implementation details.
- Define defaults, invalid-value handling, and migration of existing settings. Test saving, restoring, changing, and resetting preferences.

The final settings schema and menu organization remain open until Phase 17 is complete. The current internal boolean defaults are not necessarily the final user-facing defaults.

## Phase 19: Visual Polish And Final Validation

Status: Future.

Complete the presentation work without unnecessarily reopening the geometry architecture.

- Review the score bar background and artwork at expanded widths and refine the relative positioning of turn information, scores, weather, spectators and other indicators. Preserve the legacy appearance at its natural size where appropriate.
- Finalize sidebar artwork and the appearance of flexible background areas in both custom-color and image modes. Check both reserve-box and player-detail states, including resources and the Wide dugout multiplier if retained.
- Review minimum usable window sizes and the behavior at resize and divider limits. Check for clipping, overlap, avoidable margins, and rounding seams without treating legitimate aspect-ratio whitespace as a defect.
- Evaluate continuous resize performance: component rebuilding, backing image allocation, cache invalidation, redraws and resize/menu event handling. Make targeted improvements where measurements justify them.
- Validate all layouts and resize policies at GUI 100% and reduced preferences, across narrow, wide, tall, minimum-sized, maximized and fullscreen configurations. Check maximize/restore, layout switching, dialogs, setup drag/drop, input and overlays, status/resources, log/chat scrolling and replay controls.
- Verify settings compatibility, persistence, reset behavior and restoration across sessions. Add focused automated regression tests for defects discovered during validation, and run the full `mvn clean install` before release.

Finalize change list entries and user documentation once the target release and behavior are known.
