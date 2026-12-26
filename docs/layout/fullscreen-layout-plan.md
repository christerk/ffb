# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Use a game-style client layout in which the pitch is fitted proportionally into the available space and the surrounding GUI responds to the viewport. Rendering, input, overlays and setup dragging share the same pitch/world coordinate model. Fullscreen should use the same geometry and rendering architecture as windowed mode.

## Current Status

Updated 2026-12-25.

**Phase 20 paused.** Pitch and player rendering are complete. The GUI audit identified limitations that warrant reconsidering the design of several components before continuing visual polish and final validation.

The next objective is GUI modernization research and prototyping on a separate branch. The existing layout architecture remains the foundation for this work.

- Phases 1–14 established viewport scaling, coordinate mapping and pitch geometry.
- Phase 15 is complete for the current windowed layouts. Window snapping remains open.
- Phases 16–18 implemented live dialog resizing, animation rescaling and restoration of temporary field markings. Phase 20 covers regression testing.
- Phase 19 is complete for client settings. The selected layout persisted in a local reconnect test with an empty local-only list. A failure with the default list still needs investigation.
- Phase 21 covers fullscreen and an independent Wide layout. The current Wide arrangement can ship with the windowed release after Phase 20 validation.

The earlier class-renaming checkpoint passed `mvn clean install`. The latest visibility cleanup compiled. Run the full build again on the release branch.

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

Status: Complete for the current architecture. Additional coverage belongs in Phase 20.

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
- Earlier work moved borders inside log and chat and addressed sidebar section rounding. Phase 20 revisits these details under the current Swing layout.

### Remaining: Window snapping

Define when normal windows should snap to the composition's dimensions and how this interacts with manual resizing, divider dragging, GUI-scale changes, flexible layouts and screen constraints. The existing divider can remove spare lateral space on a width adjustment; this was deliberately retained pending the final snapping policy. Avoid unwanted snapping in maximized/fullscreen modes and do not treat legitimate aspect-ratio whitespace as an error.

The original Phase 15 checkpoint was `67f1aa249` (2026-12-02; 122 client-module tests passed). The subsequent refactor supersedes its geometry implementation and test count. Component-specific minimum sizes, artwork, performance and final validation remain in Phase 20.

## Phase 16: Dialog Layout And Lifecycle

Status: Implemented. Full desktop validation remains open in Phase 20. Historical checkpoint `61c146879` (2026-12-07).

- Preserve the desktop, visible dialogs, handlers, selections, listeners and keyboard guards during layout changes. `Dialog.updateScale()` refreshes scalable controls, packs and repositions the existing dialog after the field refresh, without game-state reinitialization.
- Base dialog packing uses 90% of calculated layout bounds. Preserve each dialog's placement policy, including pitch-centered, layout-centered, top-aligned purchase dialogs and projected player-choice anchors. Player-choice lists adapt visible rows and restore them when space permits.
- Scale fonts and icons from their original reference values, not previously rounded values. `Scalable`, `ScalableIcon`, dimension providers and font/icon caches support in-place updates. Preserve the existing pitch-versus-GUI scale policy for each dialog/control.
- Recalculate HTML, tables, lists, dropdowns, scroll areas and other size-dependent content as needed, without replacing retained control state. Replay control, emoji picker and reopened player-choice regressions were fixed and manually retested.

The field rebuild redraws active animations as of Phase 17. Phase 18 restored temporary markings for the Kick and Wizard spell prompts after layout changes.

## Phase 17: Animation Rendering And Rescaling

Status: Implemented and committed in `8fbd3da3d` and `763ecf775`. Release regression validation remains open in Phase 20.

- Retained `FieldLayerRangeRuler` as the animation drawing surface to reuse the existing compositor, layer order and dirty-region repaint path. The layer tracks the active sequence and calls `drawCurrentFrame()` after redrawing the range ruler during initialization. Sequences clear their registration on completion.
- `AnimationProjector` stores world-space endpoints and derives path progress from the distance travelled and the initial path length. It projects the current position through the live `PitchViewport` while retaining the timing basis, interception cutoff and trajectory scale curves.
- Sequences retain their current frame and position. Stationary and chained effects use field coordinates. Cards and kickoff/prayer banners recenter on the current pitch, and banners select their scale curve from the current orientation, including during a timed hold.
- `AnimationFrame` resolves icons and generated artwork, including player sprites and card fronts, through the current pitch dimension provider. Each draw records fresh pixel bounds for clearing and repainting.
- Frame redraw is separate from timer advancement, sound playback and completion callbacks. A rebuild can repaint a held frame without restarting the animation or changing its timing. `ClientCommandHandlerModelSync` still handles game-object cleanup and restoration, replay and command resumption.

In Phase 20, test passes (including interceptions and Hail Mary), kickoff and bomb flights, thrown teammates, rocks/kegs, kickoff/prayer banner holds, Breathe Fire, Trickster, Then I Started Blastin', cards and square-based effects. Check orientation changes, sprites, timing, sound, final cleanup, replay and resumption of command processing, as well as normal animations without resizing.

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
- During Phase 20, check late server settings against restored window dimensions and divider factors. Cover compatibility with older values, reset and reconnect. Defer fullscreen preferences until Phase 21.

## Phase 20: Visual Polish And Final Validation

**Status: Paused.**

The component audit exposed interdependencies between sidebar capacity, scorebar composition, minimum component dimensions, divider limits and GUI scaling. Addressing these individually would require significant work accommodating components and artwork that may be replaced during modernization.

The remaining tasks below are retained for reassessment once the future GUI design is established. Final regression and release validation remain outstanding.

See [Phase 20 GUI Audit](phase-20-gui-audit.md).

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

Comparative performance measurements remain outstanding.

### Phase 20.2: GUI Component Audit

**Status: Audit completed. Further implementation deferred.**

- Reviewed GUI components for scaling, clipping, rendering and sizing issues.
- Corrected box button rendering and sizing inconsistencies.
- Replaced ReserveBoxViewport with BoxViewport, sharing box geometry between rendering and input handling.
- Investigated replay control compression, scorebar composition, divider constraints and sidebar capacity.
- Evaluated the implications of extending the GUI preference beyond 100%.

The audit findings will inform the modernization work.

### Known issues to revisit

- At the smallest Landscape and Wide pitch sizes, check for clipping or overlap of scorebar indicators, particularly Cheering Fans and weather.
- Portrait minimum frame width may retain the previous GUI preference. Recheck minimum-size updates when native width changes are rejected.
- GUI-scale preview can accumulate pixel-rounding drift, including when cancelled. Reproduce and investigate without breaking manual resizing during the preview.
- Previously observed maximized divider scale/height instability was fixed and manually checked in Phase 15. Include it in regression validation.

### Sidebar and divider regression checks

The earlier headless measurements used the retired geometry calculator. Use them to guide testing of the current composition. Initial manual testing suggests sidebar compression has improved. Live validation remains open.

- **Reserves/Out rounding.** At 1,000 × 712 px and 75% GUI scale, drag through pitch heights of 440–443 px. The previous sidebar widths were 108, 109, 109 and 108 px for a calculated width of 108.75 px. Check the last column of the right button on both sidebars, even when the width stays constant.
- **Constrained GUI changes.** With a small pitch and fixed window width, raise the GUI preference from 25% to 100%. The previous 800 × 2,320 px case allocated 400 px per sidebar against 471.5 px required. Check preferred and actual widths, End Turn bounds and clipping with the window maximized and when a width request exceeds the screen.
- **Ordinary resizing and dragging.** Earlier sweeps found no sidebar width deficits before rounding during ordinary resize or drag, but found deficits during constrained GUI changes. Recheck both paths in Landscape and Wide. Distinguish child artwork clipping from a sidebar receiving too little width.
- **Divider and pitch alignment.** Check that the scorebar follows the pitch width and the divider stays centered when the root has a horizontal offset. Trigger setup and score updates without clicking the handle. Verify painting and hit testing, then switch layouts and cancel a preview with a dialog open.

### Historical measurements

The old calculator truncated sidebar edges separately. At 108 px wide, the right button started at x=55 and occupied 54 px, clipping its last column. A separate constrained-width test at 246 × 712 px gave sidebar sections 123 px against a preferred 145 px. End Turn extended 21 px beyond its buffer. In the 800 × 2,320 px case, the old divider offset was −608.5 and the requested width was 1,508 px. Accepting the width request removed the deficit.

The old Landscape and Wide sweeps covered sizes from 160 × 320 to 2,560 × 2,400 px in 40 px steps, excluding sizes below the former minimum. They used GUI preferences of 25–100% in five-point steps, both historical width baselines and three divider positions. No sidebar deficit appeared before rounding in 502,896 ordinary resize cases or 4,668,340 accepted drag steps. Of 1,256,580 GUI scale changes at fixed viewport size, 1,975 produced deficits, all in Landscape at the minimum divider offset.

Phase 20 is the validation gate for the features in the intended release. The current windowed layout refactor can ship after that validation with the existing Wide layout and supported display modes. Schedule the remaining work according to the agreed PR and release scope.

## GUI Modernization — Design And Prototyping

**Status: Next objective.**

Explore a modernized fantasy GUI with a retro-modern visual identity, retaining the separation between the game world and the surrounding interface.

- Establish functional requirements independently of existing component arrangements.
- Reconsider information distribution, component responsibilities and visual hierarchy.
- Explore dynamic GUI rendering using independently anchored, scaled, cropped and tiled artwork layers.
- Develop a standalone prototype supporting dynamic resizing, GUI scaling and alternative component arrangements.
- Establish artwork specifications through working renderers and placeholder assets before commissioning final artwork.
- Evaluate accessibility, larger GUI preferences and component minimum dimensions.

Development will take place on a separate modernization branch. Integration scope and sequencing will be determined after evaluating the prototype.

## Phase 21: Fullscreen And Wide Redesign

Status: Deferred. Schedule independently of the current windowed release.

- Define fullscreen entry, exit and restoration of previous window geometry and state.
- Define fullscreen compositions for available aspect ratios, including 16:9 and ultrawide. Evaluate horizontal and vertical pitch choices, GUI preferences, divider behavior and possible additional components.
- Redesign Wide as an independent layout. Retain the current implementation until its replacement is agreed and verified.
- Reuse `ClientLayoutManager`, `LayoutComposition`, viewport transforms and the rendering and input pipeline in fullscreen mode.
- Verify dialogs, rendering, input and setup dragging across display-mode and orientation changes. Apply the relevant Phase 20 release checks to the redesigned layouts, including animation redraw and temporary markings.
