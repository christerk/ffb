# Fullscreen And Dynamic Pitch Layout Plan

## Goal

Use a game-style client layout in which the pitch is fitted proportionally into the available space and the surrounding GUI responds to the viewport. Rendering, input, overlays and setup dragging share the same pitch/world coordinate model. Fullscreen should use the same geometry and rendering architecture as windowed mode.

## Current Status

Updated 2026-12-15.

- Phases 1–14 established the viewport, coordinate mapping, dynamic resizing and consistent pitch geometry.
- Phase 15 includes the original viewport-based windowed layout and the subsequent composition, divider and architecture refactors. The core architecture is complete; window snapping remains open.
- Phase 16 implemented live dialog resizing and lifecycle preservation. Full desktop validation remains part of Phase 20.
- Phase 17 implemented and committed animation rendering and rescaling through the existing pitch rendering pipeline. Release regression validation remains part of Phase 20.
- Phase 18 is complete. Temporary field marking fixes were manually tested successfully.
- Phase 19 covers settings, persistence, test updates and PR preparation. The sidebar and divider findings are deferred to Phase 20 for visual polish and final validation.
- Phase 21 is the fullscreen and Wide redesign. The current windowed layout refactor can ship before that redesign.

The windowed layout refactor has been committed, obsolete tests were removed and relevant regression tests adapted. The full `mvn clean install` was reported successful after the class renames. Final release validation remains open.

**Next task**

Continue with Settings and Persistence in Phase 19. Window snapping remains open in Phase 15.

### PR review

The change set is substantial. The earlier review checkpoint called for discussing with CJ whether to review the architecture first, review the branch in logical stages, or split the work into smaller PRs. The outcome of that discussion is not recorded here. Establish the intended release scope before expanding it further; obtain fresh Git statistics when needed.

## Current Architecture

| Class                                               | Responsibility                                                                                                                           |
| --------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| `LayoutSettings` / `Component`                      | Layout preferences and reference component dimensions.                                                                                   |
| `ClientLayoutManager`                               | Selects and manages the layout, reference dimensions, viewport and GUI scales, and calculated component bounds.                          |
| `LandscapeLayout`, `PortraitLayout`, `SquareLayout` | Declare component compositions and reference sizing policies. Wide shares Landscape with different reference dimensions until Phase 21. |
| `LayoutCalculator`                                  | Recursively measures, fits and arranges nested rows and columns, including the proportional pitch.                                       |
| `PitchViewport`, `ReserveBoxViewport`               | Coordinate transforms and geometry for pitch and reserve-box rendering and input. Animations use `PitchViewport` for projection.         |
| `AnimationProjector`                               | Projects the current point along the animation trajectory through the live pitch viewport.                                              |
| `AnimationFrame`                                   | Draws icons and generated artwork at the current pitch scale and records the affected pixel bounds.                                     |
| `FieldLayerRangeRuler`                             | Draws the range ruler and redraws the active animation frame when the pitch layers are rebuilt.                                         |
| `ClientLayoutPanel`                                 | Applies calculated bounds to Swing components; does not calculate layout geometry.                                                       |
| `LogDividerComponent`                               | Owns divider interaction and resize policy; uses the manager's sizing operations and `WindowSizing`.                                     |
| `WindowSizing`                                      | Native window dimensions, screen constraints, minimum size, grow/shrink and restoration.                                                 |
| `UserInterface`                                     | Coordinates layout application, dimension providers, viewport updates, component refresh and dialog scaling.                             |

The composition is a hierarchy of rectangles. Ordinary components use scaled reference dimensions by default; expansion and permitted shrinking are independent rules. Group flexibility is derived from the children, with proportional fitting governing the pitch branch where appropriate. Group sizing declarations can apply to ordinary descendant components. Each layout declares one pitch using `pitch()`.

The active manager is resized using the desktop dimensions. The calculator measures required space, fits the pitch and distributes surplus space, then publishes component bounds. The panel applies those bounds, the viewports and providers are updated, and components and visible dialogs are refreshed. Layout changes do not recreate gameplay prompts or trigger game-state transitions.

### Scale and geometry rules

- Normal viewport scale: `min(contentWidth / referenceWidth, contentHeight / referenceHeight)`. A reference-only adjustment at unchanged viewport dimensions can retain the current viewport scale.
- Runtime GUI scale: configured GUI percentage (25–100%) times viewport scale. Effective scale can exceed 100% on large viewports.
- Pitch scale follows the proportional fit, independently of GUI scale. Dugout icons use GUI scale and the layout's dugout multiplier.
- Reference dimensions can depend on GUI preference and divider offset. Keep fractional geometry until pixel placement; use consistent rectangle edges for rendering and input.
- Menu scaling uses the root pane; game layout uses the desktop space remaining below the menu. Avoid resize feedback between them.
- The layout calculator determines component geometry. Viewports convert coordinates for rendering and input. Active animations redraw from retained frame or trajectory progress during resize. The pass-range grid, Kick markings and Wizard spell markings are restored after layout changes.

## Phases 1–14: Viewport And Rendering Foundations

Status: Complete for the current architecture. Additional coverage belongs in Phase 20.

These phases introduced the shared pitch transform (Phases 1–4), layout application and input mapping (5–8), independent GUI and pitch scaling and resizable windows (9–12), and consistent fractional pitch geometry (14). Phase 13's separate overall scale control was superseded by Phase 15.

`PitchViewport` supplies the shared world-to-field transform (30 world units per square) and inverse input mapping. Artwork, fills, clears, overlays and hit testing use consistent world geometry; adjacent squares may occupy different whole-pixel widths. Setup dragging uses `ReserveBoxViewport` and `SetupDragHitTester` alongside the pitch transform. Decorative borders are excluded from playable hit testing. Display-sized field-layer buffers and the compositor are retained.

The intermediate `ClientLayoutResult`, old calculator and rectangle-holder architecture have since been superseded by Phase 15. Their former implementation details are not current requirements.

## Phase 15: Viewport-Based Windowed Layout

Status: Core implementation complete; window snapping remains open.

### Completed

- All four windowed layouts use the same viewport-based sizing pipeline for startup and resizing.
- Replaced layout-specific rectangle calculations with a shared compositional calculator. Layout definitions describe arrangement, expansion and shrinking rules rather than implementing geometry mathematics.
- Removed the intermediate layout result and redundant geometry calculations. Renamed `LayoutAreas` and `LayoutBox` to `ClientLayoutManager` and `LayoutCalculator`.
- Unified fractional-to-pixel conversion and removed decorative geometry spacing. Sidebar graphics now use allocated bounds, with section-height rounding handled consistently. Log/chat borders are internal to their components.
- Redesigned divider ownership: no replacement layout or composition on each drag, no `DividerAdjustment`, and a shared bounded proportional fit. The divider works in pixel dimensions; reference-unit conversions remain in the layout manager.
- Fixed and manually checked viewport-scale preservation during divider adjustments and GUI-scale changes in maximized and constrained windows. Reviewed `WindowSizing`, retained its justified minimum-size policies, and completed the architecture and naming cleanup.
- Removed obsolete tests and adapted relevant tests to the current architecture.

### Windowed arrangements

| Layout           | Arrangement                                                                                                                                                                          |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Landscape / Wide | Sidebars flank the pitch, score, and log/chat column. Log and chat share the remaining height below the score. The divider changes pitch height and corresponding composition width. |
| Portrait         | Pitch and sidebars share a row; score and log/chat sit beneath it. Sidebars match the fitted pitch height.                                                                           |
| Square           | Pitch and sidebars sit alongside the information column. Log and chat share height around the score; the column uses the remaining allocated width.                                  |

Portrait and Square support proportional and flexible resizing. Flexible mode uses the full desktop rectangle while retaining reference-based viewport scaling. Ordinary controls retain their configured GUI scale; larger log/chat areas show more text rather than independently scaling fonts.

### Window sizing and divider behavior

- Native resizing and grow/shrink/reset bindings use the same layout calculation. GUI percentage and normal window size already have persistence mechanisms. Final settings behavior belongs to Phase 19.
- Default content dimensions round reference dimensions up. Minimum content dimensions are currently half the reference dimensions, subject to native window and screen constraints. Updating the minimum does not inadvertently grow the window; switching layouts may explicitly enlarge an undersized normal window.
- Landscape/Wide divider offsets are independent per layout and default to zero. An offset is stored in reference-width units: `fittedWidth / viewportScale - defaultReferenceWidth`. Effective reference width is the baseline plus the offset; no automatic/manual null mode is needed.
- Divider dragging holds viewport scale and composition height steady, subject to native rounding. The minimum pitch scale is half the viewport scale, and the fit also respects the minimum log/chat height and available content width. A maximized window cannot widen: upward dragging can create lateral space, and downward dragging stops at the available width.
- With pitch preservation enabled, changing GUI scale adjusts the reference-width baseline and may request a native width change. Preserve pitch size where space permits; when constrained, honor GUI scale and let the pitch adapt. Without pitch preservation, GUI changes do not request width changes to preserve the pitch. Final edge cases and GUI-preview drift are covered by Phase 20.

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

Status: Next task.

- Expose pitch preservation and flexible Portrait/Square policies where appropriate. Decide final defaults and menu organization for the layouts in the release. Revisit choices specific to the redesigned layouts in Phase 21.
- Persist and reset independent per-layout divider offsets, GUI preference, layout and fullscreen choices, and normal window geometry. Handle the choices available in the current release and extend persistence to any choices introduced in Phase 21 when they are implemented. Decide whether presets are useful.
- Preserve compatibility with existing settings, handle invalid values and changing monitor constraints, and test restoration across sessions.
- Investigate saved normal window size arriving from server settings after startup has already restored local properties; ensure the intended remote preference is applied appropriately.
- Update the tests for the completed settings and persistence behavior and prepare the PR. Carry the deferred sidebar and divider findings into Phase 20.

## Phase 20: Visual Polish And Final Validation

Status: Future.

Complete presentation and release validation without unnecessarily reopening the geometry architecture.

- Refine scorebar artwork and relative positions of turn information, scores, weather, spectators and other indicators. Preserve the natural-size appearance where appropriate.
- Finalize sidebar artwork and flexible background areas in custom-color and image modes; check reserve-box/player-detail states, resources and the Wide dugout multiplier if retained.
- Review minimum usable window/component dimensions, divider limits, clipping, overlap, margins, borders and rounding seams. Adjust component expansion/shrinking rules where needed.
- Evaluate continuous resize performance, including graphics rebuilding, backing image allocation, cache invalidation, redraws and menu/resize events. Make targeted changes when measurements justify them.
- Validate all included layouts and resize policies at GUI 100% and reduced preferences across narrow, wide, tall, minimum-sized, maximized and supported fullscreen configurations. Cover maximize/restore, switching layouts, dialogs, input, setup dragging, overlays, resources, log/chat scrolling and replay controls. Include the animation and temporary field marking checks from Phases 17 and 18 for the features in scope.
- Verify settings compatibility, persistence and reset behavior. Add focused regression tests for defects and run the full `mvn clean install` before release.
- Finalize change list entries and user documentation, including the intended resize, divider and GUI-scale behaviors. Retest every documented behavior.

### Known issues to revisit

- Landscape/Wide minimum divider size: scorebar indicators may clip or overlap, particularly Cheering Fans and weather.
- Portrait minimum frame width may retain the previous GUI preference; recheck minimum-size updates when native width changes are rejected.
- GUI-scale preview can accumulate pixel-rounding drift, including when cancelled. Reproduce and investigate without breaking manual resizing during the preview.
- Previously observed maximized divider scale/height instability was fixed and manually checked in Phase 15; include it in regression validation.

### Deferred sidebar and divider findings

- **Confirmed pixel-rounding clip in the Reserves/Out row.** The headless Landscape check started at the default 1,000 × 712 px desktop viewport with Preserve Pitch Size on and a constant runtime GUI scale of 0.75. Consecutive windowed drag requests for pitch heights of 440, 441, 442 and 443 px produced sidebars 108, 109, 109 and 108 px wide. The calculated sidebar width was 108.75 px throughout. `ClientLayoutPanel.pixelBounds` truncates the left and right edges separately, so the pixel width varies with horizontal position. `BoxButtonComponent` creates its image at the actual child width, but the right-hand button starts at x=55 and is 54 px wide in both cases. Its last column falls outside the 108 px buffer. Both sidebars rebuild their child layout and buffers when the size changes, so the clipping occurs in the freshly generated image.
- **Confirmed sidebar compression on a constrained GUI scale increase.** In Landscape, generate and save the minimum divider offset of −608.5 at 25% GUI scale with Preserve Pitch Size off. For the headless reproduction, enable Preserve Pitch Size, establish an 800 × 2320 px desktop viewport at 25%, then raise the GUI preference to 100% while holding the viewport width fixed. `LandscapeLayout.prepareGuiScaleChange` keeps the previous viewport scale and requests a width of 1,508 px. The width can stay fixed in a maximized window or when the request exceeds the usable screen width. `LayoutCalculator` then compresses the sidebar bounds while `UserInterface` gives the children the full runtime scale. Each sidebar gets 400 px against a requirement of 471.5 px, a deficit of 71.5 px or **15.2%**. At 246 × 712 px, Swing gave the sections 123 px buffers against their 145 px preferred width, and the End Turn rectangle extended 21 px past its buffer. Accepting the requested width removed the deficit in the headless check. Live-window reproduction remains open.
- **Observed clipping during ordinary resizing and divider dragging, cause unconfirmed.** The headless sweep covered Landscape and Wide, desktop widths of 160–2560 px and heights of 320–2400 px in 40 px steps, GUI preferences from 25% to 100% in 5-point steps, both Preserve Pitch Size settings, and default, midpoint and minimum divider offsets. Starting viewports below the layout minimum were excluded. Across 502,896 ordinary resize cases and 4,668,340 accepted windowed and maximized drag steps, the sweep found zero sidebar width deficits before pixel rounding. The divider fit checks for room for both full-scale sidebars and the minimum pitch width. A separate sweep of 1,256,580 GUI scale changes with the viewport held fixed found 1,975 deficits, all in Landscape with the minimum drag offset. Whether the confirmed rounding clip accounts for the broader live clipping remains open.
- **Confirmed divider offset baseline shift when toggling Preserve Pitch Size.** The saved Landscape or Wide offset is relative to the default reference width. `LandscapeLayout` computes that default using the configured GUI preference when Preserve Pitch Size is on and scale 1.0 when it is off. A toggle reapplies the saved offset to the new baseline. In the Landscape reproduction at 25%, the default reference width changes from 1,072 px to 854.5 px. The same saved offset of −608.5 therefore changes the effective reference width from 463.5 px to 246 px. This is the baseline change used in the constrained-scale reproduction above.

Phase 20 is the validation gate for the features in the intended release. The current windowed layout refactor can ship after that validation with the existing Wide layout and supported display modes. Schedule the remaining work according to the agreed PR and release scope.

## Phase 21: Fullscreen And Wide Redesign

Status: Deferred. Schedule independently of the current windowed release.

- Define fullscreen entry, exit and restoration of previous window geometry and state.
- Define fullscreen compositions for available aspect ratios, including 16:9 and ultrawide. Evaluate horizontal and vertical pitch choices, GUI preferences, divider behavior and possible additional components.
- Redesign Wide as an independent layout. Retain the current implementation until its replacement is agreed and verified.
- Use the same `ClientLayoutManager`, `LayoutCalculator`, viewport transforms and rendering and input pipeline in windowed and fullscreen modes.
- Verify dialogs, rendering, input and setup dragging across display-mode and orientation changes. Apply the relevant Phase 20 release checks to the redesigned layouts, including animation redraw and temporary markings.
