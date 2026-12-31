# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Use a game-style client layout in which the pitch is fitted proportionally into the available space and the surrounding GUI responds to the viewport. Rendering, input, overlays and setup dragging share the same pitch/world coordinate model. Fullscreen should use the same geometry and rendering architecture as windowed mode.

## Current Status

Updated 2026-12-31.

**Phase 20 is complete.** The next step is to design the layout factory API before starting implementation. Final validation of the windowed release follows the factory migration.

| Phase | Description | Status |
| --- | --- | --- |
| 20 | Visual polish and component audit | Complete |
| 20.1 | Pitch and player rendering | Complete |
| 21 | Layout factory | Planned |
| 22 | Final regression and release validation | Pending |
| 23 | Fullscreen and Wide redesign | Deferred |

- Phases 1–14 established viewport scaling, coordinate mapping and pitch geometry.
- Phase 15 is complete for the current windowed layouts. Window snapping remains open.
- Phases 16–18 implemented live dialog resizing, animation rescaling and restoration of temporary field markings. Phase 22 covers regression testing.
- Phase 19 is complete for client settings. The selected layout persisted in a local reconnect test with an empty local-only list. A failure with the default list still needs investigation.
- GUI modernization and Phase 23 are separate from the windowed release. Wide retains its current arrangement through Phase 22.

The earlier class-renaming checkpoint passed `mvn clean install`. The visibility cleanup compiled at its checkpoint. Phase 22 requires a fresh clean build on the release branch.

### PR review

The change set is substantial. The earlier review checkpoint called for discussing with CJ whether to review the architecture first, review the branch in logical stages, or split the work into smaller PRs. The outcome of that discussion is not recorded here. Confirm the intended release scope and obtain fresh Git statistics when needed.

## Current Architecture

| Class                                                          | Responsibility                                                                                                                                 |
| -------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| `UserInterface`                                                | Owns the desktop and active layout. Replaces the layout root, updates dimension providers and viewports, and refreshes components and dialogs. |
| `ClientLayoutManager`                                          | Creates the selected layout, manages its root and overlays, calculates scales and preferred sizes, and applies settings and resize events.     |
| `LandscapeLayout`, `PortraitLayout`, `SquareLayout`            | Declare rows, columns, expansion and sizing policies. Wide currently uses Landscape with its own dimensions and divider preference.            |
| `LayoutSettings`                                               | Loads the layout, GUI scale and flexible resize preferences.                                                                                   |
| `Component` and `LayoutPanel`                                  | Supply reference dimensions for each layout. A panel can represent a single component or a nested group.                                       |
| `LayoutComposition`                                            | Measures nested rows and columns and builds Swing `GroupLayout` groups for positioning and space distribution.                                 |
| `PitchDivider`                                                 | Positions the handle, handles dragging, limits the requested pitch factor and saves or resets it.                                              |
| `WindowSizing`                                                 | Applies native window sizes, handles grow and shrink actions, and restores window dimensions.                                                  |
| `PitchViewport`, `BoxViewport`                                 | Convert coordinates for rendering and input. Animations use the live pitch viewport.                                                           |
| `AnimationProjector`, `AnimationFrame`, `FieldLayerRangeRuler` | Project animation progress, draw frames at the current pitch scale and restore active frames after a layer rebuild.                            |

### Composition and lifecycle

Each layout supplies one `JLayeredPane` root. `setContent()` adds its composition and `addOverlay()` adds controls above it without changing the reference size. When the layout changes, `UserInterface` removes the old root before constructing the next composition from the shared components. Dialogs and the emoji picker remain on the desktop. Settings changes within the same layout reuse the current root.

Rows sum child widths and take the greatest height. Columns sum child heights and normally take the greatest width. In a column containing the pitch, the child containing the pitch determines the reference width so a wider sibling cannot introduce space alongside the pitch. In Portrait this child is the whole row, including both sidebars.

Along the arrangement axis, fixed children keep their preferred size. Children marked with `expand()` share the remaining space equally. Expansion applies only to the immediate parent and leaves reference dimensions unchanged. Children fill the perpendicular axis.

The manager sets preferred sizes, positions the root, sizes the composition to fill it and validates the hierarchy. `UserInterface.refreshLayout()` converts the resulting field bounds to desktop coordinates and updates the viewports, components and visible dialogs. Landscape then positions the divider relative to the layout root.

### Scale and geometry rules

- On desktop resize, the viewport scale is the smaller of `desktopWidth / referenceWidth` and `desktopHeight / referenceHeight`. Reference dimensions come from the composition and the active sizing policy.
- Runtime GUI scale is the configured preference (25–100%) multiplied by viewport scale. It can exceed 100% on large displays. Dugout icons also use the layout's dugout multiplier.
- The manager multiplies the pitch factor by viewport scale to obtain the pitch scale. Portrait fits the pitch into the height left by the scaled GUI. Square preserves reference width. Landscape and Wide use their respective divider factors.
- The menu uses `guiScaleFor()` with the root pane dimensions. The game uses the desktop below the menu. Measuring the menu against that desktop could make its font size and height oscillate as the menu changes the available height.

## Phases 1–14: Viewport And Rendering Foundations

Status: Complete for the current architecture. Additional coverage belongs in Phase 22.

These phases introduced the shared pitch transform (Phases 1–4), layout application and input mapping (5–8), independent GUI and pitch scaling and resizable windows (9–12), and consistent fractional pitch geometry (14). Phase 13's separate overall scale control was superseded by Phase 15.

`PitchViewport` supplies the shared world-to-field transform (30 world units per square) and inverse input mapping. Artwork, fills, clears, overlays and hit testing use consistent world geometry; adjacent squares may occupy different whole-pixel widths. Setup dragging uses `BoxViewport` and `SetupDragHitTester` alongside the pitch transform. Decorative borders are excluded from playable hit testing. Display-sized field-layer buffers and the compositor are retained.

The intermediate `ClientLayoutResult`, old calculator and rectangle-holder architecture have since been superseded by Phase 15. Their former implementation details are not current requirements.

## Phase 15: Viewport-Based Windowed Layout

The four windowed layouts now share the same composition and sizing pipeline. The manager handles startup, resizing and reset. Swing positions the children. This replaces the earlier rectangle calculator and the per-layout installation and removal methods.

### Windowed arrangements

| Layout           | Arrangement and resize behavior                                                                                                           |
| ---------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| Landscape / Wide | Sidebars flank a column containing the pitch, score and a log/chat row. The row takes the remaining height. Log and chat split its width. |
| Portrait         | The pitch and sidebars form a row above the score and log/chat row. Flexible resizing uses the full desktop height.                       |
| Square           | The pitch and sidebars sit beside an expanding column with the score between log and chat. Flexible resizing uses the full desktop width. |

Flexible resizing changes the space available to the composition. Log and chat can show more text at the same runtime GUI scale. The manager centers the root horizontally when space remains.

### Window sizing and divider behavior

- Startup and reset use the reference dimensions, rounding the width up. On a GUI scale change, Square preserves its width. Other layouts request the preferred composition width at the current desktop height.
- Landscape and Wide each have a pitch factor that defaults to `1.0`. The divider sits across the bottom edge of the field. It shares the layout root with the composition, so switching layouts removes both together.
- Dragging converts the requested pitch height into a factor at the current viewport scale. The divider rejects nonpositive heights and requests that leave no room below the score. It limits pitch width to the available window width after reserving space for both sidebars.
- A drag requests a horizontal resize without rebuilding the layout. Releasing the handle saves a changed factor. Reset restores the default factor before resizing the window and then saves it.
- Earlier work moved borders inside log and chat and addressed sidebar section rounding. Phase 20 completed the visual polish. Phase 22 retains targeted boundary checks.

### Remaining: Window snapping

Define when normal windows should snap to the composition's dimensions and how this interacts with manual resizing, divider dragging, GUI-scale changes, flexible layouts and screen constraints. The existing divider can remove spare lateral space on a width adjustment; this was deliberately retained pending the final snapping policy. Avoid unwanted snapping in maximized/fullscreen modes and do not treat legitimate aspect-ratio whitespace as an error.

The original Phase 15 checkpoint was `67f1aa249` (2026-12-02; 122 client-module tests passed). The subsequent refactor supersedes its geometry implementation and test count. Phase 22 covers remaining minimum-size and artwork checks, performance and final validation.

## Phase 16: Dialog Layout And Lifecycle

Status: Implemented. Full desktop validation remains open in Phase 22. Historical checkpoint `61c146879` (2026-12-07).

- Preserve the desktop, visible dialogs, handlers, selections, listeners and keyboard guards during layout changes. `Dialog.updateScale()` refreshes scalable controls, packs and repositions the existing dialog after the field refresh, without game-state reinitialization.
- Base dialog packing uses 90% of calculated layout bounds. Preserve each dialog's placement policy, including pitch-centered, layout-centered, top-aligned purchase dialogs and projected player-choice anchors. Player-choice lists adapt visible rows and restore them when space permits.
- Scale fonts and icons from their original reference values, not previously rounded values. `Scalable`, `ScalableIcon`, dimension providers and font/icon caches support in-place updates. Preserve the existing pitch-versus-GUI scale policy for each dialog/control.
- Recalculate HTML, tables, lists, dropdowns, scroll areas and other size-dependent content as needed, without replacing retained control state. Replay control, emoji picker and reopened player-choice regressions were fixed and manually retested.

The field rebuild redraws active animations as of Phase 17. Phase 18 restored temporary markings for the Kick and Wizard spell prompts after layout changes.

## Phase 17: Animation Rendering And Rescaling

Status: Implemented and committed in `8fbd3da3d` and `763ecf775`. Release regression validation remains open in Phase 22.

- Retained `FieldLayerRangeRuler` as the animation drawing surface to reuse the existing compositor, layer order and dirty-region repaint path. The layer tracks the active sequence and calls `drawCurrentFrame()` after redrawing the range ruler during initialization. Sequences clear their registration on completion.
- `AnimationProjector` stores world-space endpoints and derives path progress from the distance travelled and the initial path length. It projects the current position through the live `PitchViewport` while retaining the timing basis, interception cutoff and trajectory scale curves.
- Sequences retain their current frame and position. Stationary and chained effects use field coordinates. Cards and kickoff/prayer banners recenter on the current pitch, and banners select their scale curve from the current orientation, including during a timed hold.
- `AnimationFrame` resolves icons and generated artwork, including player sprites and card fronts, through the current pitch dimension provider. Each draw records fresh pixel bounds for clearing and repainting.
- Frame redraw is separate from timer advancement, sound playback and completion callbacks. A rebuild can repaint a held frame without restarting the animation or changing its timing. `ClientCommandHandlerModelSync` still handles game-object cleanup and restoration, replay and command resumption.

In Phase 22, test passes (including interceptions and Hail Mary), kickoff and bomb flights, thrown teammates, rocks/kegs, kickoff/prayer banner holds, Breathe Fire, Trickster, Then I Started Blastin', cards and square-based effects. Check orientation changes, sprites, timing, sound, final cleanup, replay and resumption of command processing, as well as normal animations without resizing.

## Phase 18: Temporary Field Marking Rendering

Status: Complete. The implemented fixes were manually tested successfully.

- The pass-range grid renders again after layout changes.
- Kick target square markings and the K marker are restored after layout changes and cleared when the dialog closes.
- Lightning Bolt and Fireball markings are restored after layout changes.
- Movement path previews were investigated and intentionally left unchanged because normal mouse interaction restores them immediately.
- The review of other temporary markings identified no confirmed issues requiring changes.

The fixes were limited to rendering and temporary marking lifecycle management, with command processing and game logic unchanged.

## Phase 19: Settings And Persistence

**Client implementation complete.** Verify the remaining server persistence issue separately before release.

### Implemented

- Layout Settings previews layout selection, GUI percentage and independent flexible resize options for Portrait and Square. Confirm saves the selection. Cancel restores the saved settings. The controls stay steady during preview and the menu refreshes when the dialog closes.
- `ClientLayoutManager.settingsChanged()` handles GUI scale and fill changes. Only a change of layout replaces the active root.
- Existing clients retain the `setting.pitch.orientation` key. The default configuration enables both flexible resize options. Window size and the Landscape and Wide pitch factors are local by default. Users can change which settings stay local.
- The client caches saved properties per coach and sends the settings outside the local-only list to the server. Incoming server settings can replace cached values before UI initialization.

### Open persistence check

The local server received the selected layout, but reconnecting restored an older value with the 71-character default `setting.localSettings` list. In a subsequent test with an empty list, Portrait persisted. Changing `client.ini` alone did not change the outgoing list in the first retest.

The checked-in `DbInitializer` defines `ffb_user_settings.value` as `VARCHAR(40)`. A rejected insert could roll back the entire settings save. The test changed which properties were uploaded as well as the list length. The actual schema, a rollback and production impact remain unconfirmed.

- Compare outgoing and incoming settings for the same coach and layout. Check the effective local-only list, the database column definition and the server transaction log.
- If confirmed, handle the schema correction separately, covering both fresh and existing databases. Verify persistence again with the intended defaults.
- During Phase 22, check late server settings against restored window dimensions and divider factors. Cover compatibility with older values, reset and reconnect. Defer fullscreen preferences until Phase 23.

## Phase 20: Visual Polish And Component Audit

**Status: Complete.**

The windowed visual polish and component audit are complete. The [Phase 20 GUI audit](phase-20-gui-audit.md) records the original findings, manual observations and deferred work. Phase 22 retains the targeted checks for the release build.

### Phase 20.1: Pitch And Player Rendering

Status: Complete.

Visual validation during continuous resizing exposed player sprites moving relative to the pitch. The investigation identified inconsistencies between viewport-based positioning and independently scaled artwork, leading to a broader rendering refactor.

- Align pitch artwork, team logos, markings and player sprites with the viewport transformation.
- Preserve fractional positioning and upright sprite orientation across layouts.
- Separate player appearance selection from rendering through PlayerAppearance and PlayerIconFactory.
- Centralize player rendering across pitch layers, dugouts, animations and Swing consumers.
- Preserve pixel-art sharpness, decoration interpolation, opacity composition and destination-resolution text rendering.
- Migrate thrown and scattered players to viewport-based rendering.
- Update regression tests to account for fractional positioning and rasterization.

Manual visual checks passed, including player stability during resizing. All 138 client-logic tests passed at this checkpoint.

Rendering responsibilities, design decisions and accepted trade-offs are documented in PLAYER_RENDERING.md.

Phase 22 includes comparative performance measurements during continuous resizing.

### Phase 20.2: GUI Component Audit

**Status: Complete.**

- Unified box rendering and reserve selection geometry through `BoxViewport`. Reserve and Out buttons now share the same bounds for painting and mouse input.
- Updated sidebar banners and stonework, fitted End Turn and status artwork to actual component bounds, and aligned player card overlays, injury markers, stat values and highlights with scaled artwork.
- Centered the scorebar, revised indicator and weather placement and added compact turn formatting. The divider limits pitch factors to 0.88–1.40 in Landscape and 0.70–1.10 in Wide.
- Updated replay controls to use the available width and position buttons and hit areas relative to the centered Pause button.
- Reviewed sidebar capacity, chat input, popups, menus and the implications of GUI preferences above 100%.

### Manual validation

Repeated GUI scaling and preview cancellation showed **no accumulated rounding drift**. Landscape and Wide showed no persistent sidebar clipping in the scale, maximize and restore cases inspected. Manual checks covered populated scorebars near divider limits, the Square arrangement and replay playback and resizing. The replay bar failed to appear once when entering replay while spectating. Subsequent checks could not reproduce it.

The audit retains separate follow-ups for chat and log rescaling and scrolling, resource capacity and the faint player stat fringe at some scales.

## Phase 21: Layout Factory

**Status: Planned.**

Make layout definitions self-contained and automatically discoverable before fullscreen and GUI modernization work begins. Design the API separately before implementation.

### Scope

- Use the project's existing discovery infrastructure. Remove centralized layout registration and unnecessary layout-specific branches in creation, sizing and rendering.
- Give each layout ownership of its identity, metadata, reference dimensions and policies, including orientation, scaling, resizing and divider behavior. Share default dimensions and let layouts override them. Simplify `Component.java` so it no longer enumerates dimensions for every layout.
- Integrate discovered layouts automatically with selection, preview, cancellation, saving and restoration. Preserve `setting.pitch.orientation` and its existing values.
- Migrate Landscape (`pitchLandscape`), Portrait (`pitchPortrait`), Square (`layoutSquare`) and Wide (`layoutWide`). Preserve appearance, geometry and behavior, including Wide's current composition and independent divider preference.

### Initialization dependency

At startup, `UserInterface` loads the selected layout and creates dimension providers and viewports before constructing the shared Swing components. The runtime layout manager needs those components to build its composition. The selected definition must therefore supply metadata and reference dimensions before the manager exists. Resolve this dependency for both startup and live layout changes without requiring Swing components to discover a layout. The API design will determine how to meet this constraint.

### Regression testing and acceptance

Cover discovery, selection and round trips of existing saved values. Compare reference dimensions, scaling, component bounds and resize policies for all four layouts against the pre-migration behavior. Exercise startup, switching, preview cancellation and reset. Verify the extension process with a test fixture using existing capabilities.

**Acceptance criterion**

A developer can introduce a new layout using existing components and rendering capabilities by adding a single Java class without modifying existing production files.

**Out of scope** are new production layouts, fullscreen, GUI modernization, an independent Wide redesign, layout profiles and save/load management, and Sevens support.

## Phase 22: Final Regression And Release Validation

**Status: Pending.**

### Settings and runtime regression checks

- Resolve the Phase 19 persistence investigation. Verify saving and reconnecting with the intended local-only defaults, older values and late server settings. Check restoration and reset of window geometry and both divider factors.
- Repeat the Phase 16 desktop checks with dialogs open during resizing, layout changes and preview cancellation. Verify placement, retained state, input and keyboard guards.
- Run the Phase 17 animation cases during resizing and orientation changes and at a stable size. Check replay, timing, cleanup and command resumption.
- Repeat the Phase 18 pass-range, Kick, Lightning Bolt and Fireball checks. Verify redraw after a layout change and removal when the prompt closes.

### GUI regression checks

- Repeat the [audit's targeted checks](phase-20-gui-audit.md#targeted-checks-for-reviewers) for reserve selection boundaries, constrained window sizing, narrow replay controls and scorebar tooltips. Recheck replay entry while spectating.
- Check scorebar indicators at minimum pitch sizes in Landscape and Wide. Recheck Portrait's minimum frame width after a rejected native resize request.
- Repeat GUI scaling and cancellation with manual window resizing during preview. Confirm that rounding remains stable. Recheck maximized divider scale and height after the Phase 15 fix.

### Sidebar and divider regression checks

The earlier headless measurements used the retired geometry calculator. Use them to guide boundary checks against the current Swing composition.
The earlier headless measurements used the retired geometry calculator. Use them to guide testing of the current composition. Initial manual testing suggests sidebar compression has improved. Live validation remains open.

- **Reserves/Out rounding.** At 1,000 × 712 px and 75% GUI scale, drag through pitch heights of 440–443 px. The previous sidebar widths were 108, 109, 109 and 108 px for a calculated width of 108.75 px. Check the last column of the right button on both sidebars, even when the width stays constant.
- **Constrained GUI changes.** With a small pitch and fixed window width, raise the GUI preference from 25% to 100%. The previous 800 × 2,320 px case allocated 400 px per sidebar against 471.5 px required. Check preferred and actual widths, End Turn bounds and clipping with the window maximized and when a width request exceeds the screen.
- **Ordinary resizing and dragging.** Earlier sweeps found no sidebar width deficits before rounding during ordinary resize or drag, but found deficits during constrained GUI changes. Recheck both paths in Landscape and Wide. Distinguish child artwork clipping from a sidebar receiving too little width.
- **Divider and pitch alignment.** Check that the scorebar follows the pitch width and the divider stays centered when the root has a horizontal offset. Trigger setup and score updates without clicking the handle. Verify painting and hit testing, then switch layouts and cancel a preview with a dialog open.

### Historical measurements

The old calculator truncated sidebar edges separately. At 108 px wide, the right button started at x=55 and occupied 54 px, clipping its last column. A separate constrained-width test at 246 × 712 px gave sidebar sections 123 px against a preferred 145 px. End Turn extended 21 px beyond its buffer. In the 800 × 2,320 px case, the old divider offset was −608.5 and the requested width was 1,508 px. Accepting the width request removed the deficit.

The old Landscape and Wide sweeps covered sizes from 160 × 320 to 2,560 × 2,400 px in 40 px steps, excluding sizes below the former minimum. They used GUI preferences of 25–100% in five-point steps, both historical width baselines and three divider positions. No sidebar deficit appeared before rounding in 502,896 ordinary resize cases or 4,668,340 accepted drag steps. Of 1,256,580 GUI scale changes at fixed viewport size, 1,975 produced deficits, all in Landscape at the minimum divider offset.

### Performance and release checks

- Evaluate continuous resize performance across all four layouts. Compare pitch and player rendering with the earlier implementation under equivalent conditions and record the results.
- Run the final regression suite, document results and remaining limitations, and update the layout and rendering documentation.
- Run `mvn clean install` on the release branch and review the results before release.

Phase 22 is the validation gate for the windowed release with the existing Wide layout and supported display modes.

## GUI Modernization — Design And Prototyping

**Status: Deferred until after the layout factory.**

Explore a modernized fantasy GUI with a retro-modern visual identity, retaining the separation between the game world and the surrounding interface.

- Establish functional requirements independently of existing component arrangements.
- Reconsider information distribution, component responsibilities and visual hierarchy.
- Explore dynamic GUI rendering using independently anchored, scaled, cropped and tiled artwork layers.
- Develop a standalone prototype supporting dynamic resizing, GUI scaling and alternative component arrangements.
- Establish artwork specifications through working renderers and placeholder assets before commissioning final artwork.
- Evaluate accessibility, larger GUI preferences and component minimum dimensions.

Development will take place on a separate modernization branch. Integration scope and sequencing will be determined after evaluating the prototype.

## Phase 23: Fullscreen And Wide Redesign

Status: Deferred. Schedule independently of the current windowed release.

- Define fullscreen entry, exit and restoration of previous window geometry and state.
- Define fullscreen compositions for available aspect ratios, including 16:9 and ultrawide. Evaluate horizontal and vertical pitch choices, GUI preferences, divider behavior and possible additional components.
- Redesign Wide as an independent layout. Retain the current implementation until its replacement is agreed and verified.
- Reuse `ClientLayoutManager`, `LayoutComposition`, viewport transforms and the rendering and input pipeline in fullscreen mode.
- Verify dialogs, rendering, input and setup dragging across display-mode and orientation changes. Apply the relevant Phase 22 release checks to the redesigned layouts, including animation redraw and temporary markings.
