# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Move the client toward a game-style layout model where the pitch is treated as the world and the Swing GUI is laid out around it. The layout responds to the current client content size, computes the available pitch viewport, and uses a central pitch viewport to convert between pitch/world coordinates and client-content coordinates.

The requested direction is:

- GUI components keep their configured scale unless a resize policy explicitly says otherwise.
- The pitch/world is fitted into the available pitch area while preserving aspect ratio.
- Rendering, input, animation, sketches, and setup drag/drop use the same viewport-derived coordinate model.
- Fullscreen should eventually run the same layout pass as normal resizing.

## Current Status

Phases 1-13 are implemented or partially implemented. Phases 13 and 14 are complete. Phase 14 uses shared world-coordinate rendering in place of the integer-tile implementation preserved on `gui-placement`. GUI placement and fullscreen policy remain separate decisions.

Phase 12 completed in this branch:

- remove fixed/dynamic layout recipe duplication
- stop using a temporary layout result as a measurement source
- make startup and resize use the same layout path
- keep pitch fitting as one coherent operation that returns bounds and exact scale together
- keep GUI/world separation clear enough for future resize policy work

## Scale Concepts

The layout must distinguish configured scale from runtime resize behavior.

- GUI scale controls non-pitch UI sizes such as sidebars, chat, log, buttons, icons, fonts, timers, and menus.
- Configured pitch scale is the user/configured pitch scale before runtime fitting.
- Runtime pitch fit scale is derived from the available pitch area.
- Effective pitch scale is the configured pitch scale plus any runtime fit scale required by the active resize policy.

The original single `LayoutSettings.scale` concept has started to split into `guiScale`, `pitchScale`, and `dugoutScale`. This is useful, but the naming and ownership still need care because scale policy will become configurable.

## Current Architecture

The current implementation is organized around these boundaries:

```text
LayoutSettings / Component
  -> configured component dimensions

ClientLayoutCalculator
  -> calculates runtime layout from current content size

LayoutAreas
  -> describes major topology regions: rails, pitch area, panel area

PitchViewport
  -> owns pitch bounds and pitch/world coordinate conversion

ClientLayoutResult
  -> carries runtime bounds and pitch scale for one layout pass

ClientLayoutPanel
  -> applies calculated bounds to Swing components

UserInterface
  -> orchestrates resize, layout calculation, viewport updates, and repaint
```

The current viewport uses explicit conversion methods such as `worldToScreen(...)`, `screenToWorld(...)`, `toLocal(...)`, and `toFieldCoordinate(...)`. It does not currently expose `AffineTransform` instances directly. That remains a possible later cleanup if it simplifies rendering/input consistency.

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

Note: `runtimeGuiScale()` is carried for the upcoming resize-policy step, where GUI scale may become runtime policy output.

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

`LayoutSettings` now has separate GUI, pitch, and dugout scales. This is an important step, but it is not the final resize-policy design.

## Phase 10: Make The Window Resizable

Status: Done.

The frame is resizable and resize events recompute the layout result, update the pitch viewport, update component bounds, and redraw the field.

## Phase 11: Fit Pitch To Available Space

Status: Done / being refined.

Dynamic pitch fitting exists. The pitch fit produces both:

- integer pitch bounds
- exact runtime pitch scale

Current visual behavior:

- bottom-panel layouts top-align the fitted pitch inside the pitch area and place score/log/chat after the fitted pitch
- right-panel layouts keep the panels in the right-side panel area

This replaces the older wording that simply said to center the pitch inside the available area. Centering is not the rule for every topology.

## Phase 12: Normalize Layout Data Flow

Status: Done.

The goal of this phase is to make fixed startup layout and dynamic resize layout the same calculation.

Important design point:

```text
There should not be separate fixed and dynamic rectangle recipes.
```

The old fixed layout is just the result of running the same runtime layout flow with the configured/natural content size.

Implemented flow:

```text
LayoutSettings + available content size
  -> resolve component dimensions
  -> LayoutAreas.arrange(...)
  -> fit pitch into pitch area
  -> place GUI panels
  -> ClientLayoutResult
```

`LayoutAreas` should own major topology only:

- home rail
- away rail
- pitch area
- panel area
- the rule that bottom panels follow the fitted pitch

`ClientLayoutCalculator` should own:

- dimension resolution
- pitch fitting
- final result assembly
- local score/log/chat panel placement

Remaining note: score/log/chat placement still contains local rectangle arithmetic. That is acceptable for now because it is contained and named by intent.

## Phase 13: Add Configurable Resize Scaling Policy

Status: Done.

The client offers an overall scale and a GUI scale control. Changing overall scale resizes the current window proportionally; changing GUI scale resizes the composed layout around the current pitch scale. The GUI slider ranges from 25% to 100%; larger interface elements require a larger overall scale or future layout changes. Manual window resizing scales the complete layout while preserving its proportions. If the window has a different aspect ratio, the layout is centered in the available space.

The earlier on/off resize policy has been removed. The reference layout uses the selected GUI scale so it does not reserve space for larger interface components.

## Phase 14: Consistent Pitch Geometry

Status: Done.

The goal is consistent pitch artwork, overlays, clearing and input at continuous scales. Equal whole-pixel square sizes are not a requirement. Adjacent squares can cover different numbers of pixels while remaining equal in world coordinates.

Keep phase 13's continuous fitting and scale controls. `PitchViewport` supplies one world-to-field transform, using 30 world units per square, and inverse mapping for input. The playable grid is centered inside the field allowance; the exact scale still comes from the layout calculation. The source artwork's one-unit border surrounds that same grid.

Keep the existing display-sized layer buffers and compositor. Square geometry is transformed at drawing time. Fills and clears use the same non-antialiased shape path; screen-facing decorations retain pixel insets, and sprites retain their existing cached scale and upright orientation. Repaint rectangles enclose the transformed geometry; their integer rounding must not be reused to determine fill coverage. Normal input and setup dragging share the viewport inverse, testing pixel centers and excluding the decorative border.

Validation covers all four layouts at fractional scales, including adjacent fills, clearing, artwork alignment, input boundaries and setup dragging. The client was visually checked and the project passed `mvn clean install`.

## Phase 15: Viewport-Based Windowed Layout

Status: Planning.

Use the available client content size as the baseline, allocate space to the GUI, and fit the pitch into the remaining area. Phase 13 describes the current implementation; its proportional composition scaling and overall scale control are not the target behavior for this phase.

### Intended experience

- Retain Landscape, Wide, Portrait and Square as windowed compositions while working out their individual placement rules.
- Window resizing changes the available viewport; panels respond to that space instead of scaling the whole composition as a single image.
- Keep the percentage GUI slider while testing viewport-based sizing. The readable range, values above 100%, and possible named presets remain open.
- Remove overall scale as a separate composition zoom. A window-size shortcut is an open usability choice, not a prerequisite.
- Persist the selected layout, GUI setting and window size along with other relevant settings. Define initial defaults and recovery when saved bounds do not fit the available screen.
- Fit the pitch into its allocated area with its aspect ratio preserved, using the existing shared viewport for rendering and input. Any space inside that area is distinct from gaps between GUI regions.

### Layout and sidebar direction

For Landscape, place the sidebars along the viewport edges and let the bottom information region fill the width between them. Sidebar width and the height of the lower region depend on viewport dimensions and GUI scale; the pitch area receives the remainder. Define sizing rules separately for each layout.

The dynamic portion of the sidebar is the space between the status icons and the tab controls / buttons. The intended behavior is that the reserve or player-detail section scales proportionally with sidebar width, including its contents, and stays grouped with the tabs near the top. A narrower sidebar therefore produces a proportionally smaller player section rather than stretching it vertically. Additional rail height goes into the interval below the tabs and above the status icons. Validate the exact anchoring and section bounds in the client, including both reserve-box and player-detail states, and keep controls usable. Expanding a region does not by itself add reserve slots or change player interaction rules. The exact relationship between viewport width, GUI size and sidebar width remains to be defined.

For each layout, define and validate where rails, score, log, chat and pitch go; what regions can grow; where their contents anchor; and how artwork and backgrounds cover the resulting bounds. Establish how GUI scale and viewport size affect panel dimensions and the size of fonts, icons and controls. Validate these rules with the actual components.

### Sidebar design and validation

The sidebar is shared across layouts. Its parent supplies its bounds and the effective GUI dimensions; the sidebar lays out its own contents without selecting a layout topology. LayoutAreas determines the rail regions: Landscape and Square extend rails through the content height, Portrait ends them at the bottom information area, and Wide currently follows Landscape's topology. Validate the intended Wide behavior and all four layouts rather than assuming identical available shapes.

Within each rail:

- Place the reserve/KO/casualty box or player details at the top, followed immediately by the box tabs. Preserve their aspect and scale their contents with the effective sidebar width; do not add slots merely because the rail is taller.
- Keep turn/dice/status and resources in their existing order as the lower group. Allocate extra height to the flexible interval between the tabs and that group; evaluate bottom anchoring and exact grouping with real game states.
- Paint the flexible interval using the configured color or temporary artwork. Existing illustrated sections do not form an automatically extendable banner. Record the eventual artwork requirements after the geometry is validated.
- When the available height is insufficient for the scaled top and lower groups, do not overlap or clip them silently. Determine the minimum usable bounds and an appropriate fallback as part of viewport sizing; do not invent a final policy before testing.

Current constraints: SideBarComponent uses BoxLayout and its children set fixed minimum, preferred and maximum scaled dimensions. Each section renders its own background and several use fixed-size image buffers. ReserveBoxViewport derives hit testing from the calculated reserve bounds and scaled box squares. Any changes to width, placement or scale must keep actual reserve-box bounds, drawing, clicking and setup drag/drop aligned. Wide also has an existing dugout scale factor; validate its icon and slot behavior explicitly rather than assuming every sidebar dimension shares one scale.

Before implementation, map the rail bounds and minimum content requirements for all four layouts. Then prototype one shared sidebar behavior with placeholder backgrounds and exercise it in each layout, at default and smaller GUI settings and several viewport shapes. Check both sides, reserve and player-detail views, box tabs, turn/status controls, resources, tooltips, resize and setup drag/drop. Verify that controls remain grouped, readable and reachable and that the extra space appears only in the intended interval. Compare color and graphics modes; temporary art demonstrates geometry, not final appearance.
### Work and validation

1. Map region boundaries and component constraints for all four layouts. Design shared sidebar behavior, then prototype and validate it incrementally in each layout. Keep runtime results separate from persisted settings and preserve the shared pitch transform.
2. Explore flexible sidebar and information regions with color backgrounds or temporary placeholders. Do not treat the earlier Portrait prototype's proportional spreading or tiled texture as a final design.
3. Check default and smaller usable GUI sizes, multiple window sizes and aspect ratios, minimum dimensions, startup and restoration. Define behavior when the requested GUI and pitch do not fit; avoid clipping or unusable controls.
4. Validate player details, reserve boxes, tabs, status and resource controls, setup drag/drop, log/chat and rendering/input alignment in relevant game states.
5. Record the dimensions, anchors and stretchable or repeatable regions needed for final artwork. Artwork can follow once layout requirements are understood; do not stretch existing banner segments as an assumed solution.

Exact panel sizing formulas, scale limits, text/icon scaling, GUI presets, and any window-size shortcut remain open until tested. The earlier Portrait experiment is evidence for discussion, not an accepted solution.

Release notes: Do not add change list entries for ongoing layout work yet. When the target release is known and the behavior is finalized, add an appropriate user-facing entry to that release's change list.

## Phase 16: Fullscreen

Status: Future.

Fullscreen should use the same viewport-based layout principles and shared pitch transform. Switching display mode, determining available screen bounds and restoring the windowed state remain window-management work.

A promising direction is to offer horizontal and vertical pitch choices and arrange the GUI around the selected orientation and screen space. The exact arrangements, whether GUI size is shared with windowed mode, and how panels adapt to different screen shapes remain open. Fullscreen may eventually accommodate additional components; do not assume existing panels must consume all spare space.


## Known Rough Edges

- `LayoutSettings` scale naming is still confusing because GUI, pitch, and dugout scale are now separate but the final resize-policy API is not done.
- `ClientLayoutResult.runtimeGuiScale()` is present for the upcoming resize-policy work.
- `ClientLayoutCalculator` still has local rectangle arithmetic for score/log/chat placement.
- The branch is broad because layout, coordinate conversion, rendering, input, animation, dialogs, and setup drag all depend on pitch position/scale.
