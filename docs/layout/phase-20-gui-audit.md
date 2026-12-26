# Phase 20 — Windowed GUI component audit

**25 December 2026 · Static review · No implementation changes**

The main functional risks are selecting the wrong reserve player after a scale change and losing access to replay controls in narrow layouts. Both can occur even when Swing assigns the expected component bounds.

This review covers the windowed GUI and setup hit testing. Pitch and player rendering are covered by Phase 20.1. All percentages below refer to runtime GUI scale. Pixel examples follow from the code. No live client tests were run for this audit.

## Geometry and input findings from code

### Window constraints

`ClientLayoutManager` assigns the same truncated width to both Landscape and Wide sidebars at a given runtime GUI scale. The previous calculator rounded their edges separately. A steady sidebar width can still leave a child drawing outside its buffer.

On a GUI preference change, `resizeWidth()` requests the preferred content width and uses it to lay out the root. `WindowSizing` skips the request when maximized. If the root exceeds the desktop, centering can put both outer edges off screen even when each sidebar receives its preferred width.

`PitchDivider` positions its handle relative to the root and limits pitch width after reserving the sidebars. Its vertical bounds allow a one-pixel pitch or a one-pixel log/chat row. They do not guarantee usable controls.

### Reserve and Out boxes

**Fixed**

`BoxComponent` draws rows below the current title but retains the largest title height ever measured in `fMaxTitleOffset`. `UtilClientPlayerDrag` passes that value through `SetupDragHitTester` to `ReserveBoxViewport`. After scaling down, hovering can identify one player while pressing near the top of the same slot selects the player above.

Two other differences exist between slot rectangles and drag coordinates. Integer division maps points just above the first row into that row. The column clamp maps any unused right margin to the last column. For example, three 48 px columns leave one pixel unused in a 145 px Landscape box.

### Sidebar components

`SideBarComponent` lays out its children before creating their buffers. The reserve box and player details share bounds. No allocation defect was established in the sidebar itself.

| Component                 | Finding                                                                                                                                                                                                                                   |
| ------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `BoxButtonComponent`      | At 75% in Landscape, the right button starts at x = 55 and spans 54 px in a 108 px buffer. The final column is clipped on both sides.                                                                                                     |
| `TurnDiceStatusComponent` | At 35% in Landscape, End Turn starts at x = 1 and spans 50 px in a 50 px buffer. Waiting and referee artwork starts at y = 1 and uses the full buffer height, losing the bottom row.                                                      |
| `PlayerDetailComponent`   | At 50% in Landscape, the card overlay starts at x = 76 in a 72 px panel. Injury markers retain fixed positions and sizes. Stat highlights use fixed insets inside scaled boxes.                                                           |
| `ResourceComponent`       | The resource section absorbs the height rounding remainder. The grid has 12 slots and displays up to four counters per slot. A thirteenth distinct slot would exceed the array. Whether current game states can require one remains open. |

### ScoreBarComponent

At 100% runtime GUI scale and 600 px wide in Landscape or Wide, the following rectangles overlap when the indicators are present. Ranges include both endpoints.

| Indicator          | Horizontal range |
| ------------------ | ---------------- |
| Spectators         | 423–488 px       |
| Away Cheering Fans | 472–503 px       |
| Weather            | 499–598 px       |

The tooltip regions overlap as well. Cheering Fans takes precedence where they intersect. At Square's 260 px reference width, Away Cheering Fans and weather overlap by 2 px. The spectator count begins outside the spectator tooltip rectangle. The turn text and scores have no collision check against neighboring indicators.

### Replay controls

**In progress.**

`ReplayControl` positions its buttons using the scaled reference width. At 100% in Landscape, Skip Forward starts at x = 314 and is inaccessible in a 300 px control. At 50%, the speed label baseline remains at y = 18 in a 13 px buffer. Hit testing uses horizontal bounds only. An odd icon gap leaves a one-pixel strip between adjacent hit areas.

## Chat and log

- `LogComponent` and `ChatComponent` delegate positioning to Swing. Chat input padding is calculated only at construction.
- `ChatLogDocument` recreates named styles. Indentation and paragraph spacing remain fixed. `ChatLogTextPane` does not recreate existing `OffsetIcon` images or offsets on scale changes. Check earlier and newly appended messages side by side for font and emoji size differences.
- `ChatLogScrollPane` tests whether the current position minus the previous maximum is less than two. This is also true far above the bottom, so new content can interrupt reading.

## Checks requiring live validation

| Area               | What to check                                                                                                                                                                                                                                                                                                                                                                                                     |
| ------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Layout and divider | Repeat the 1,000 × 712, 75% Landscape check at pitch heights 440–443 px. Compare preferred and actual widths. Raise GUI preference from 25% to 100% with a constrained window and compare root and desktop bounds. Check divider alignment with a horizontally offset root, maximize/restore and preview cancellation. Repeat in Wide. The retired calculator's deficits remain unverified in the current layout. |
| Sidebar            | Check crowded Out categories (eight rows at 48 px leave 46 px for five titles in Landscape), Wide dugout icons, long names, keywords, skill lists, multiple dice rolls and status messages. Check the expandable background in image mode.                                                                                                                                                                        |
| Resources          | Check both teams with small icons and multiple counters. Counter offsets use slot dimensions relative to the icon origin. Include additional inducement capacity in the redesign discussion.                                                                                                                                                                                                                      |
| Chat popups        | Check `ChatButtonComponent` and `EmojiPicker` near desktop edges, including fifth-row visibility. Check `Autocomplete` for clipped rows and stale popup bounds during resizing.                                                                                                                                                                                                                                   |
| Menu               | `GameMenuBar` rebuilds menus on scale changes. `FfbMenu` delegates sizing and uses scalable player icons. Check access to the rightmost menus in narrow windows.                                                                                                                                                                                                                                                  |

## Architectural considerations for modernization

Evaluate standardizing component responsibilities around Swing's native layout lifecycle.

- `initLayout()` — Preferred dimensions and scale-dependent configuration.
- `doLayout()` — Internal geometry derived from actual component bounds.
- `paintComponent()` — Rendering using the calculated geometry.

Evaluate the need for backing buffers individually. Simple components may benefit from direct painting.

Use `ReplayControl` as the initial reference implementation before extending this approach to other components.
