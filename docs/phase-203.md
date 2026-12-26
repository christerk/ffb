# Phase 20.3 — Native player artwork migration

## Preparation

- [x] **P1.** Migrate sprite positioning and clearing to fractional viewport coordinates.
- [x] **P2.** Use nearest-neighbour interpolation for pitch artwork.
- [x] **P3.** Audit player icon consumers.
- [x] **P4.** Extract sprite and abstract icon generation.
- [x] **P5.** Separate player marking generation.
- [x] **P6.** Complete focused migration review.

## 1. PlayerIconFactory — Native artwork ← Next

- [ ] **1.1** `getPlayerSprite()` — extract sprites at native resolution.
- [ ] **1.2** `getAbstractIcon()` — generate abstract icons at native resolution.
- [ ] **1.3** `getBasicIcon()` — use native `MAX_ICON` dimensions and unscaled ball/bomb decorations.
- [ ] **1.4** `getIcon()` — use native state decorations, preserving ordering and opacity.
- [ ] **1.5** Remove marking composition from `getIcon()`.
- [ ] **1.6** Remove unnecessary `DimensionProvider` parameters and update overloads.

## 2. Swing consumers

- [ ] **2.1** `getScalableBasicIcon()` — produce destination-sized artwork.
- [ ] **2.2** `getScalableIcon()` — produce destination-sized artwork with independently rendered markings.
- [ ] **2.3** Migrate `FfbMenu`.
- [ ] **2.4** Migrate `MissingPlayersMenu`.
- [ ] **2.5** Verify existing scalable consumers require no changes.

## 3. FieldLayerPlayers

- [ ] **3.1** Review fractional destination bounds for native sprites.
- [ ] **3.2** Apply viewport transformation to player artwork.
- [ ] **3.3** Overlay player markings at destination resolution.
- [ ] **3.4** Align clipping, clearing and dirty rectangles.
- [ ] **3.5** Verify ball and bomb rendering remains unaffected.

## 4. BoxComponent

- [ ] **4.1** Apply dugout scaling and slot positioning to native artwork.
- [ ] **4.2** Overlay destination-resolution markings.
- [ ] **4.3** Verify clearing and redraw behaviour.

## 5. FieldLayerOverPlayers

- [ ] **5.1** Migrate thrown players.
- [ ] **5.2** Migrate scattered players, preserving their 75% scale.
- [ ] **5.3** Verify painted bounds, removal and move-square restoration.

## 6. Animations

- [ ] **6.1** Migrate `AnimationSequenceThrowing`.
- [ ] **6.2** Migrate `AnimationSequenceChained` (Trickster).
- [ ] **6.3** Preserve animation-specific scaling, marking composition and group opacity.
- [ ] **6.4** Verify frame bounds and clearing.
- [ ] **6.5** Verify unrelated projectiles and effects retain their existing scaling.

## 7. Validation

- [ ] **7.1** Update `UtilClientThrowTeamMateTest` and affected fixtures.
- [ ] **7.2** Compile and run automated tests.
- [ ] **7.3** Verify all icon settings, decorations and markings.
- [ ] **7.4** Verify pitch resizing and absence of player jitter.
- [ ] **7.5** Verify landscape, portrait and square layouts.
- [ ] **7.6** Verify dugouts, menus and dialogs at different GUI scales.
- [ ] **7.7** Verify thrown players, scattered players and animations.
- [ ] **7.8** Review the complete diff for regressions and unnecessary changes.
- [ ] **7.9** Commit.

---

## Agreed constraints

- Preserve the native 40×40 canvas and existing cropping behaviour.
- Keep the factory independent of the viewport.
- Apply artwork scaling once at the destination.
- Render player markings at destination resolution.
- Preserve existing graphical composition and rendering order.
- Preserve coding style and avoid unrelated changes.
- No new classes, caches or rendering layers planned.
- One coherent migration commit covering sections 1–7.
