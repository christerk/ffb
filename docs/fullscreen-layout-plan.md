# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Move the client toward a game-style layout model where the pitch is treated as the world and the Swing GUI is laid out around it. The layout responds to the current client content size, computes the available pitch viewport, and uses a central pitch viewport to convert between pitch/world coordinates and client-content coordinates.

The requested direction is:

- One GUI percentage and the current viewport determine the effective GUI scale. Changing the percentage keeps the window size.
- The pitch/world is fitted into the available pitch area while preserving aspect ratio.
- Rendering, input, animation, sketches, and setup drag/drop use the same viewport-derived coordinate model.
- Fullscreen should eventually run the same layout pass as normal resizing.

## Current Status

Phase 15 is complete on `viewport-layout` (checkpoint `67f1aa249`, 2026-12-02). All four windowed layouts use the shared pitch transform introduced in Phase 14 and the same viewport-based calculation for startup and resizing. Layout-specific geometry is implemented by `LandscapeLayout`, `PortraitLayout`, and `SquareLayout`, with shared calculations in the abstract `LayoutAreas` class. Wide currently reuses `LandscapeLayout` with its own reference component dimensions. The old `ClientLayoutCalculator` has been removed.

The client module passed all 122 tests at the Phase 15 checkpoint after the final Landscape reference geometry correction. Portrait and Landscape were visually checked following their reference geometry changes; Square was checked with both resize policies and required no corresponding change. This closes the windowed geometry phase, not the final visual and release validation of the entire client.

Phase 16 is implemented on `layout-dialog` through `61c146879` (2026-12-07). The desktop, active dialogs, and dialog handlers now survive layout changes, and visible dialogs update their fonts, icons, geometry, and placement in place. The replay control, emoji picker, and reopened player-choice regressions have been reproduced, fixed, and manually retested. Dialog lifecycle and modal behavior fixes are also included. Full desktop validation remains open; the Phase 15 test result is not a test result for the current HEAD.

The next checkpoint is a discussion with CJ about reviewing the existing PR. Further implementation is paused pending that discussion. Fullscreen and Wide redesign, settings and persistence, and visual polish remain in Phases 17–19. Temporary field markings and in-flight animation rendering have been identified as separate future phases (20 and 21). Both are confirmed limitations of the current resize behavior and are deliberately deferred rather than treated as completed fixes.

## PR Review Checkpoint

Status: Pending discussion with CJ.

The existing change set is already substantial. The immediate question is how to make review manageable, not how to implement the remaining phases. Discuss whether CJ would prefer reviewing the architecture first, reviewing the existing branch in logical stages, or splitting the work into smaller PRs. No split or further expansion of the implementation has been decided.

The following is the read-only Git review snapshot for `layout-dialog` at `61c146879`, before this documentation update:

| Comparison                                         | Files | Lines added | Lines removed |
| -------------------------------------------------- | ----: | ----------: | ------------: |
| `master...HEAD` (PR diff, merge base `d9186453c`)  |   192 |       6,497 |         1,686 |
| Direct comparison of `master` and `HEAD`           |   281 |       6,544 |         6,129 |
| `67f1aa249..HEAD` (Phase 15 checkpoint)            |   245 |       8,554 |         2,440 |
| `5f95a3ce7..HEAD` (Phase 16, after upstream merge) |    96 |       1,677 |           628 |

The full PR diff includes 165 files in `ffb-client-logic`, 24 in `ffb-client`, two in `ffb-common`, and this plan. At the time of the review, local `master`, `origin/master`, and `upstream/master` all pointed to `4c66fcc73`. The direct tip comparison includes 26 commits reachable only from master, including newer Squig Rage work. The Phase 15 checkpoint comparison also includes the upstream re-roll and Skill Settings changes merged at `5f95a3ce7`. The 192-file PR diff and the 96-file Phase 16 diff therefore describe different review scopes; the larger comparison counts should not be interpreted as additional implementation work in Phase 16.

The review found a clean working tree and did not compile or run tests. These statistics describe the reviewed commit, not future changes to the plan or branch.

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
  -> component and field initialization/refresh as needed
  -> update visible dialog scales, sizes, and positions
```

Rules:

- Runtime layout calculations must not mutate settings. Divider adjustment returns the next layout and requested viewport width. `UserInterface` installs the layout and passes the width request to `WindowSizing`.
- Each layout owns its geometry and resizing policies. New layouts should not require changes to the mathematics of existing layout implementations.
- The reference geometry must reflect the chosen policy where necessary, so proportional scaling does not reserve avoidable lateral space. Spare space due to viewport aspect ratio or an active fitting constraint is legitimate.
- Viewports must not make layout decisions.
- Components must not infer runtime layout from preferred sizes.
- Exact pitch scale must be produced by pitch fitting, not reverse-engineered from rounded pitch bounds.
- Layout changes must not be treated as game-state transitions. Keep existing dialog instances and active handlers; update their geometry after the field and components have been refreshed.
- Temporary field markings and active animations are exceptions to fully reconstructible rendering today; their future lifecycle is addressed in Phases 20 and 21.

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

Status: Implemented on `layout-dialog` through `61c146879`. Full desktop validation remains open. Temporary pitch markings and in-flight animations are deferred to Phases 20 and 21.

### Architecture and lifecycle

The geometry of an active dialog is now updated independently of game-state transitions. `UserInterface` retains the current `ClientLayoutResult`, exposes the layout bounds, and preserves the existing desktop when rebuilding components. Normal resizing, GUI-scale preview, divider adjustments, and layout switching update the dimension providers and viewports and apply the new component bounds. Visible dialogs are then updated using `Dialog.updateScale()`.

`Dialog.updateScale()` walks the content tree, updates `Scalable` controls, packs the dialog, and reapplies its positioning policy. Placement is recalculated even when the effective scale does not change. On ordinary resizing the dialog update follows field refresh; on a full component reinitialization it follows `init(null)`, so it no longer runs before the field is initialized.

The relayout path no longer calls `ClientState.reinitializeLocalState()` or resets the `DialogManager` shown parameter to force a new handler. Startup and normal game-state updates still drive the manager. Retaining dialog instances preserves their control models, selections, close listeners, and keyboard guards instead of recreating login, progress, replay choice, or gameplay prompts. The lifecycle changes are recorded in `637c1c54e`, `b20f7827e`, and `896540c85`.

### Sizing and positioning

Base packing caps dialog width and height at 90% of the calculated layout bounds. Default placement centers horizontally in the layout and vertically over the pitch, with the top edge clamped to the layout. About, help and statistics dialogs, License, and standalone Buy Cards center on the full layout. The three combined or inducement purchase dialogs align 10 pixels below the top edge. Team Setup uses the common packing path without its former fixed minimum.

`DialogPlayerChoice` retains its logical field coordinate and projects the anchor through `PitchViewport`. It clamps the vertical position, using default centering when no usable pitch anchor exists. Each pack tries the full list and reduces the visible row count when required, allowing rows to return when more space is available. When a coach cancels the Skip confirmation, the retained chooser is shown again and its scale and position are refreshed. The existing GTK attachment-time `pack()` behavior remains unchanged; the reopening fix is localized to the player-choice handler.

What's New, Chat Commands, Credits, Game Statistics, and Key Bindings retain their editor panes and regenerate HTML when the effective GUI scale changes. Their preferred sizes are recalculated during packing. Game Statistics retains its tabs and scales the tab font. License retains its text area and recomputes its monospaced font and scroll-pane size.

### Swing controls, fonts, icons, and scale policy

Custom Swing wrappers implement `Scalable` and retain an unscaled reference font. Each update derives the displayed font from that baseline rather than repeatedly scaling an already rounded font. Custom styles use `setReferenceFont()`. This covers buttons, labels, checkboxes, combo boxes, lists, menus and menu items, text and password fields, progress bars, radio controls, tabs, and tables. Tables also retain a separate reference header font. Checklist renderers refresh explicitly and invalidate cached cell sizes. Chat input uses the same font-scaling mechanism instead of its previous font-reset workaround.

`DimensionProvider` supplies font and icon scaling helpers, and `FontCache` can supply reference fonts. Controls retain their original dimension provider. The base dialog provider follows pitch scale, as do player checklists. HTML and License content, About artwork, and chat input use GUI scale. The relayout pass refreshes both kinds of consumers; a broad change to the dialog scale policy is not part of the retained implementation.

`ScalableIcon` retains an image supplier and resolves a replacement from the current cache, factory, or renderer when rescaled. Labels and buttons retain ordinary icons and respect replacement or removal. This is used for resource icons, block and penalty-shootout dice, checklist sprites, inducement table sprites, About artwork, and Skill Settings help icons. Inducement models refresh their icon cells in place without replacing row data or selections.

Game and team selection tables recompute row heights, column widths, and scroll viewport size from the current metrics. Inducement tables recompute scaled columns, icon rows, and viewports. Petty Cash and Sound Volume recompute constraints previously captured at initialization. Inducement dropdowns use the `BasicComboBoxUI` sizing changes to avoid selected-value clipping. Login recreates its titled borders during packing.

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

### Known geometry and persistence issues to revisit

The earlier static branch review identified the following additional cases. They have not been resolved in the current regression-fix work and should be reproduced or rechecked against the final implementation before changes are made:

- Landscape at minimum divider scale: scoreboard indicators can clip or overlap, particularly Cheering Fans and weather.
- Maximized Landscape/Wide divider: width-limited adjustments may change the effective GUI scale and miss the requested pitch height.
- Portrait: the frame minimum width may retain the previous GUI preference after a GUI-scale change.
- Saved normal window size: startup can read local properties before server settings arrive; the received remote value may not be applied to the open frame. Revisit under Phase 18 when defining persistence behavior.

Finalize change list entries and user documentation once the target release and behavior are known. Release validation should cover the phases included in the intended release; Phase 19 is a validation gate, not a requirement to execute all numbered phases in order.

## Phase 20: Temporary Field Marking Rendering

Status: Deferred. Confirmed resize regression; design not yet agreed.

The Kick skill prompt can remain visible while its two shaded landing squares and K marker disappear after resizing. The handler currently draws the squares directly into `FieldLayerRangeRuler` and draws a `FieldMarker` directly into `FieldLayerMarker`. Field refresh reconstructs the layers from the game/field model, but these particular temporary markings are not part of that reconstructible state. The existing dialog remains open and is not recreated, so the original drawing code is not invoked again. Correcting the order of dialog scaling relative to field initialization does not by itself restore the markings.

This exposes a broader distinction between the logical lifetime of a marking and its rendered pixels. Normal and transient field markers already have a model-backed rendering path; range-ruler content is reconstructed from the range-ruler model. Temporary client-side highlights do not consistently use equivalent state-driven rendering. The existing transient marker mechanism may be suitable for the K marker, but the two colored squares do not have a verified equivalent. Its ownership, synchronization, and removal behavior need investigation before choosing that approach.

The goal is to make temporary field visuals reconstructible at the current viewport without altering game decisions or extending their intended lifetime. The scope should include Kick, temporary target selections and other client-side highlights, with an audit of related marking paths. Distinguish regressions introduced by the new layout from older limitations rather than treating all temporary-marking issues as new defects.

- Establish the existing ownership and lifecycle of each marking, including explicit clearing, dialog completion, handler replacement, and game-state changes.
- Keep logical coordinates and appearance separate from pixel buffers where needed; redraw using the current pitch geometry.
- Reuse existing marking mechanisms where appropriate. Decide whether a generalized field-layer solution or a smaller handler-based refresh is the better fit after inspection; neither is an agreed implementation.
- Ensure a resize neither resurrects dismissed markings nor changes game state, sends commands, or recreates a gameplay prompt.
- Test Kick both before and after answering, across resize, orientation changes, and layout switches. Verify normal and transient field markers, range rulers, and other temporary selection highlights do not regress.

No Kick fix is claimed in the current branch. The attempted local and generic redraw approaches have not produced an agreed solution. This work is intentionally separated from the current PR review checkpoint.

## Phase 21: Animation Rendering And Rescaling

Status: Deferred. Confirmed in-flight resize limitation; proposed architecture requires further design.

Ball, bomb, and kickoff animations have been observed not to rescale correctly during client resizing. The subsequent read-only animation investigation identified two related causes:

- `AnimationProjector` retains projected pixel endpoints, current position and interception cutoff. Several sequences also retain scaled sprites, square centers, field centers, or orientation-dependent scale curves from construction. After a viewport change, the next frame can use stale geometry or a stale image even though the icon cache was invalidated.
- Animations currently draw into the range-ruler layer. Field resizing replaces buffers, and `refreshField()` reinitializes that layer even when buffer dimensions do not change. This erases the displayed animation frame. A kickoff banner can disappear during a timed hold because no drawing occurs until the hold finishes.

The source audit identifies the following affected or potentially affected animation paths:

| Animation family                                                                             | Dependencies to address                                                                                                              |
| -------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| Ball passes, Hail Mary passes, kickoff flight, bomb throws, thrown teammates, rocks and kegs | Shared `AnimationProjector` pixel path and `AnimationSequenceThrowing` scaled sprite.                                                |
| Kickoff event and prayer banners                                                             | `AnimationSequenceKickoff` cached field center and orientation-dependent scale curve.                                                |
| Breathe Fire, Trickster, Then I Started Blastin'                                             | Shared projector or `AnimationSequenceChained` cached square centers; Trickster captures a player sprite before `IN_THE_AIR`.        |
| Cards, bomb explosions, Fireball, Lightning, Zap, fumbled kegs                               | Card center and generated image; square-based effects generally retain logical coordinates but still need their held frame restored. |

The intended behavior is to retain logical animation progress (world-space path fraction or frame index), project the current frame through the current `PitchViewport`, and redraw it at its current scale. Resizing must not advance or restart an animation, replay its sound, change its completion timing, or interfere with game-command processing.

The following is the proposed design direction, not an approved implementation:

1. Separate animation drawing from the range-ruler layer using a dedicated animation `FieldLayer`, if the existing compositor supports the separation cleanly. Keep dirty bounds and buffer replacement local to animation rendering. Preserve rendering order and partial repaint behavior.
2. Track flight progress independently of pixels in `AnimationProjector`. Preserve launch-time timing, interception cutoff, and size curves, including stationary/same-square effects. Resolve current positions, orientation and sprite scale when rendering. Regenerate cached card and player sprites when needed without losing their original appearance.
3. Separate frame advancement from drawing the current frame. Timer ticks advance and render; field reconstruction only renders the retained frame, including during a timed hold. Keep completion and restoration of hidden game objects in `ClientCommandHandlerModelSync`.

These changes should be designed, tested, and committed in coherent stages. Verification should include an intercepted pass, bomb and kickoff flights, an orientation switch during a kickoff banner hold, a thrown teammate, Trickster and stationary Breathe Fire, and normal animation behavior without resizing. Check timing, sounds, final cleanup, replay behavior, and resumption of command processing.

This is a separate refactor because of its breadth and potential timing regressions. It is not required to expand the current branch before discussing the existing PR review with CJ.
