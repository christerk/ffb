# Phase 20 — Windowed GUI component audit

**Static review · 25 December 2026**

**Updated after manual checks · 31 December 2026**

This audit covers the windowed client, sidebar rendering and setup hit testing. Phase 20.1 covers pitch and player rendering.

The two main risks were selecting the wrong reserve player after resizing and losing access to replay controls in a narrow window. The reserve selection fix was already recorded in the original audit. Replay controls now use the available width.

The measurements below describe the original findings. Percentages in those examples refer to the effective GUI scale, which combines the GUI setting and the window scale. The manual checks were visual and interactive. Exact boundary cases worth repeating are listed separately.

## Findings and changes

### Reserve and Out boxes

**Fixed.** After scaling down, hovering over a slot could identify one player while pressing near its top selected the player above. `BoxComponent` retained the largest title height in `fMaxTitleOffset`. That stale offset reached `ReserveBoxViewport` through `UtilClientPlayerDrag` and `SetupDragHitTester`.

Two boundaries matter when reviewing the fix. A point just above the first row could map to row zero through integer division. The column clamp could also select the last player from the unused right margin. In a 145 px box, three 48 px columns leave one such pixel.

### Sidebar rendering

`SideBarComponent` assigns child bounds before creating their image buffers. The clipping occurred inside individual components.

| Component | Original finding | Change |
| --- | --- | --- |
| `BoxButtonComponent` | At 75% in Landscape, the right button started at x = 55 and spanned 54 px in a 108 px buffer. | Reserve and Out split the actual width. The right button receives any odd pixel. Painting and mouse input use the same rectangles. |
| `TurnDiceStatusComponent` | At 35%, End Turn started at x = 1 in a 50 px buffer and was itself 50 px wide. Waiting and referee images lost their bottom row. | The button uses the available width and its scaled height. Status artwork fills the component from the origin. |
| `PlayerDetailComponent` | At 50%, the card started at x = 76 in a 72 px panel. Niggling injury markers kept fixed positions and sizes. | The card position and injury marker geometry now scale with the GUI. |

**Player stats.** The old code multiplied a rounded box width and applied fixed insets. Stat values and highlights could drift away from the white areas of the overlay. Both now use the same rectangles, calculated from the rendered panel size when graphics are initialized.

Both 145 × 430 overlays have 22 × 14 px stat interiors at y = 192. Their left edges are at x = 5, 33, 61, 90 and 118. The extra pixel between AG and PA is present in both images. The artwork is unchanged. A faint one-pixel fringe remained visible at some scales.

### Scorebar and pitch divider

**Updated.** At 600 px wide and 100% in Landscape or Wide, the original spectator area (x = 423–488) overlapped Away Cheering Fans (472–503), which also overlapped weather (499–598). The tooltip regions intersected. In Square, fans and weather overlapped by 2 px at the 260 px reference width.

The score stays centered. Team indicators, the spectator count and weather use revised positions. Turn text can use tighter spacing. The divider now limits how far the pitch can shrink or expand to leave room for the scorebar and chat.

| Layout | Minimum pitch factor | Maximum pitch factor |
| --- | ---: | ---: |
| Landscape | 0.88 | 1.40 |
| Wide | 0.70 | 1.10 |

### Replay controls

**Button positioning fixed.** Skip Forward originally started at x = 314 in a 300 px control at 100% in Landscape. `ReplayControl` now paints at its actual size. Drawing and hit testing use button positions relative to the centered Pause button. The bar failed to appear once when entering replay while spectating. Subsequent manual checks of playback and resizing passed, and the initial failure could not be reproduced.

## Manual validation

| Area | Observed result |
| --- | --- |
| Landscape and Wide | No persistent sidebar clipping was reported after changing GUI scale, maximizing or restoring the window. |
| Scorebar and divider | Checked the full set of indicators, including two-digit scores, with the divider near its limits. Also checked the Square arrangement. |
| Sidebar content | Long names, keywords, skill lists, crowded Out boxes, multiple dice rolls and resource counters remained usable in the cases inspected. |
| Chat input and popups | Input padding, emoji selection and autocomplete looked correct. The emoji picker closes intentionally when the chat bounds change. |
| Menus | Help remained accessible as the window narrowed. |

## Targeted checks for reviewers

- **Setup selection.** Scale down, then compare hover and drag selection near a row boundary. Check that the unused right margin selects nobody.
- **Window sizing.** In Landscape at 1,000 × 712 and 75% effective scale, compare preferred and actual widths at pitch heights of 440–443 px. With the window maximized, preview a GUI setting change from 25% to 100%. Check both outer edges before confirming, then repeat with Cancel and in Wide. `WindowSizing` skips resize requests while maximized.
- **Replay.** Try Skip Forward at 300 px width. At 50% effective scale, check the speed label in both directions. The original baseline was y = 18 in a 13 px buffer. Check adjacent hit areas when the icon gap is odd.
- **Scorebar.** With all indicators present, verify that hovering the spectator count, fans and weather shows the corresponding tooltip in Landscape and Square.

## Deferred work

- **Chat and log.** Existing text and emoji can retain their previous size after a scale change. Review this separately alongside the scroll condition in `ChatLogScrollPane`, which can move readers to the bottom when new content arrives.
- **Resource capacity.** `ResourceComponent` has 12 slots with up to four counters per slot. Whether a legal game state needs a thirteenth distinct slot remains open.
- **Fullscreen and modernization.** Revisit player overlay interpolation and the remaining stat fringe. Use `ReplayControl` as a reference when deciding which components can paint directly and which benefit from a backing image.
