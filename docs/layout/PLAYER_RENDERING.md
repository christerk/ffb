I'd propose the following as the rendering architecture document, written for both current reviewers and future contributors.

# Player rendering architecture

## Purpose

Player rendering must remain consistent across pitch layouts, fractional scaling, animations and user interface components.

The rendering architecture separates player appearance, graphical composition and spatial transformations. Each consumer can determine where and at what size a player is rendered while sharing the same rendering implementation.

## Responsibilities

| Component           | Responsibility                                                       |
| ------------------- | -------------------------------------------------------------------- |
| `PlayerAppearance`  | Determines what a player looks like.                                 |
| `PlayerIconFactory` | Renders the selected appearance.                                     |
| `PitchViewport`     | Converts logical pitch coordinates into local rendering coordinates. |
| `FieldLayer`        | Establishes rendering contexts and manages updated areas.            |
| `DimensionProvider` | Provides reference dimensions and context-specific scaling.          |
| `IconCache`         | Loads and caches graphical assets.                                   |
| `ScalableIcon`      | Regenerates Swing icons when their scale changes.                    |

## Player appearance

`PlayerAppearance` describes the visual representation of a player independently of its destination.

It resolves:

- Sprite selection, team colours and orientation.
- Acting and idle poses.
- Abstract player icons.
- Ball and bomb possession.
- Player state and action decorations.
- Visibility and opacity.
- Permanent and transient markings.

Appearance construction is separated from drawing so that consumers can select an appropriate representation without duplicating game-state interpretation.

### Appearance selection

| Method                                       | Purpose                                                                                                |
| -------------------------------------------- | ------------------------------------------------------------------------------------------------------ |
| `fromPlayer()`                               | Resolves the complete player appearance from the current game state.                                   |
| `fromPlayer()` with an explicit state        | Resolves an appearance using a previously captured player state.                                       |
| `fromPlayer()` with state filtering disabled | Allows consumers to display players whose current state would otherwise suppress their representation. |
| `basic()`                                    | Selects artwork using explicit team, pose and possession information.                                  |

Basic appearances are used when the player's current game state does not describe the representation required by the consumer. A thrown player, for example, must remain visible during flight despite being hidden from the normal pitch layer.

## Rendering API

`PlayerIconFactory` exposes two principal rendering operations.

| Method         | Result                                                                           |
| -------------- | -------------------------------------------------------------------------------- |
| `drawPlayer()` | Renders an appearance directly into a supplied graphics context.                 |
| `getIcon()`    | Produces a destination-sized `BufferedImage` containing the rendered appearance. |

Both operations share the same rendering implementation.

Consumers that already own a graphics context can render directly. Consumers requiring an image can request a completed bitmap.

The factory has no dependency on `PitchViewport`.

## Coordinate systems and transformations

Pitch geometry is expressed in logical world coordinates.

| Element       | Reference dimensions |
| ------------- | -------------------- |
| Pitch square  | 30 × 30              |
| Player canvas | 40 × 40              |

The player canvas intentionally extends beyond the boundaries of a pitch square. These reference dimensions preserve the existing artwork alignment and clipping behaviour.

`PitchViewport` owns the conversion between world and local coordinates.

### Pitch geometry

`worldToLocalTransform()` applies the viewport position, scale and orientation to pitch geometry.

Pitch artwork and tackle zones follow this transformation.

### Upright sprites

`uprightToLocalTransform()` projects a world position through the viewport while preserving the upright orientation of the sprite.

This distinction is particularly important in portrait layouts, where the pitch rotates while players remain upright.

The transformation supports both field coordinates and arbitrary world positions, allowing stationary players and animated players to share the same positioning logic.

An additional scale factor supports representations such as scattered players and changing sprite sizes during flight.

### Fractional positioning

Sprite positioning retains floating-point precision throughout the transformation.

For example, at a scale of `1.137`, a player canvas occupies `45.48` local units. Prematurely converting this dimension to an integer introduces an independent rounding decision that can cause visible movement relative to the pitch during resizing.

Integer bounds are calculated when required for raster operations, clipping and repaint management.

## Artwork and interpolation

Different graphical elements have different rendering requirements.

| Element                | Rendering policy                        |
| ---------------------- | --------------------------------------- |
| Player sprites         | Nearest-neighbour interpolation         |
| Graphical decorations  | Bilinear interpolation                  |
| Player markings        | Text rendered at destination resolution |
| Ordinary Swing artwork | Existing asset-scaling policy           |

Nearest-neighbour interpolation preserves the appearance of pixel-art sprites. Bilinear interpolation improves the appearance of graphical decorations, particularly diagonal lines and curved edges.

The interpolation policy is applied to individual rendering operations so that decorations can be smoothed independently of the underlying sprite.

## Composition and opacity

Player rendering preserves the following composition order:

1. Player artwork.
2. Ball or bomb possession.
3. State and target decorations.
4. Action decoration.
5. Group opacity.
6. Used-player or blitz check.
7. Player markings.

### Faded players

When a player is faded, the artwork and applicable decorations are first composed into a temporary image. The resulting composite is then drawn at 70% opacity.

Applying opacity independently to each overlapping element would produce different transparency values where those elements overlap.

The temporary image preserves destination resolution and fractional positioning.

Players rendered at normal opacity do not require this intermediate image.

Checks and player markings are applied after the fade so they retain their intended opacity.

## Player markings

Player markings are rendered independently of the source sprite artwork.

Text is rasterized using the destination graphics transformation, preserving readability as the viewport scale changes.

Markings retain their existing placement, colour and permanent/transient combination rules.

They are rendered as part of the individual player's composition so that the existing ordering between players, balls and bombs is preserved.

## Rendering consumers

| Consumer                    | Rendering approach                                                         |
| --------------------------- | -------------------------------------------------------------------------- |
| `FieldLayerPlayers`         | Direct rendering through the viewport transformation.                      |
| `FieldLayerOverPlayers`     | Direct rendering of basic appearances for picked-up and scattered players. |
| `AnimationSequenceThrowing` | Direct rendering at an animated world position.                            |
| `AnimationSequenceChained`  | Destination-sized player bitmap composed with animation effects.           |
| `BoxComponent`              | Destination-sized bitmap using the dugout dimension provider.              |
| Swing menus and dialogs     | Destination-sized icons through `ScalableIcon`.                            |

### Throw Team-Mate

The player's basic appearance is captured when the animation is created.

Each frame projects the current world position through the active viewport and applies the additional flight scale.

Capturing the appearance avoids repeating appearance selection during every frame. Changes to artwork settings during flight take effect on subsequent appearances.

Projectile animations retain their existing bitmap-based rendering path.

### Trickster

Trickster uses the player's saved state because the animation temporarily changes the current state to `IN_THE_AIR`.

The animation retains its existing bitmap-based composition. This allows artwork, decorations and markings to shrink and fade together.

This introduces an additional scaling operation during the animation. The trade-off was accepted to preserve the existing animation behaviour and avoid introducing animation-specific opacity handling into the general player renderer.

### Dugouts

Dugouts use their own dimension provider, which incorporates the applicable UI and dugout scaling.

The factory produces a bitmap at the requested destination size, which the dugout centres within the corresponding slot.

### Swing icons

`getScalableIcon()` and `getScalableBasicIcon()` provide convenience methods for Swing consumers.

They encapsulate appearance construction and regeneration when the scale changes.

Some menus are rebuilt during layout updates and therefore do not directly require `ScalableIcon.rescale()`. The same API is retained across Swing consumers to keep icon creation consistent and avoid exposing regeneration details at individual call sites.

Ordinary Swing repaints reuse the completed bitmap.

## Clearing and repaint bounds

Rendering and repaint calculations must account for the complete destination footprint of a sprite.

A player may extend beyond its pitch square. Updating an individual square therefore requires consideration of neighbouring players whose artwork overlaps the updated area.

Fractional destination bounds are rounded outwards when calculating integer repaint rectangles.

Rasterized coverage can differ from logical dimensions at fractional pixel boundaries. Rendering tests should account for this distinction while continuing to verify positioning, coverage and complete removal.

## Guidelines for new consumers

When introducing a new player rendering consumer:

1. Select the appropriate `PlayerAppearance`.
2. Determine whether the consumer requires direct rendering or a completed bitmap.
3. Establish the destination transformation or dimension provider.
4. Delegate player composition to `PlayerIconFactory`.
5. Account for the complete rendered footprint when managing repaint bounds.

Avoid introducing independent player-state interpretation, additional pitch scaling calculations or consumer-specific decoration composition.

## Performance considerations

The architecture retains native artwork caching and supports direct sprite rendering without requiring a newly scaled player bitmap for every pitch draw.

Temporary images remain necessary for group opacity and consumers requiring completed bitmaps.

The current implementation prioritizes rendering consistency, maintainability and correct composition. Comparative performance has not been measured.

---

I'd use **`PLAYER_RENDERING.md`** as the filename. It's sufficiently specific to distinguish this document from the broader layout architecture, which covers substantially more than player rendering.
