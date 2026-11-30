package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.layout.LayoutAreas.ReferenceSize;

import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Calculates the client layout for one content size.
 *
 * This class resolves configured component dimensions, arranges the major
 * layout areas, fits the pitch into its available area, and returns the bounds
 * consumed by Swing components and viewports.
 */

public class ClientLayoutCalculator {

    private static final double MINIMUM_VIEWPORT_FRACTION = 0.5;
    private static final double MINIMUM_DIVIDER_SCALE = 0.5;

    public ClientLayoutResult calculate(LayoutSettings settings,
            Dimension availableSize) {

        ClientLayout layout = settings.getLayout();

        Dimension sidebar = Component.SIDEBAR.dimension(layout);
        Dimension pitch = Component.FIELD.dimension(layout);
        Dimension score = Component.SCORE_BOARD.dimension(layout);
        Dimension log = Component.LOG.dimension(layout);
        Dimension chat = Component.CHAT.dimension(layout);

        ReferenceSize reference = LayoutAreas.referenceContentSize(
                settings, sidebar, pitch, score, log, chat);

        double viewportScale = viewportScale(availableSize, reference);
        double guiScale = settings.getGuiScale() * viewportScale;

        double allocatedWidth = reference.width * viewportScale;
        double allocatedHeight = reference.height * viewportScale;

        Rectangle layoutBounds = calculateLayoutBounds(settings,
                availableSize, allocatedWidth, allocatedHeight);

        LayoutAreas areas = LayoutAreas.arrange(settings, layoutBounds,
                allocatedWidth, sidebar, pitch, score, log, chat,
                guiScale, viewportScale);

        Dimension reserveBox = scale(
                Component.BOX.dimension(layout), guiScale);

        Rectangle homeReserveBox = new Rectangle(
                areas.homeRail.getLocation(), reserveBox);

        return new ClientLayoutResult(
                availableSize,
                layoutBounds,
                viewportScale,
                areas.pitch,
                areas.homeRail,
                homeReserveBox,
                areas.awayRail,
                areas.score,
                areas.log,
                areas.chat,
                areas.logDivider,
                areas.pitchScale,
                guiScale,
                guiScale);
    }

    public double guiScale(LayoutSettings settings, Dimension availableSize) {
        return settings.getGuiScale()
                * viewportScale(availableSize, referenceContentSize(settings));
    }

    private double viewportScale(Dimension availableSize, ReferenceSize reference) {
        return Math.min(
                availableSize.width / reference.width,
                availableSize.height / reference.height);
    }

    private Rectangle calculateLayoutBounds(LayoutSettings settings,
            Dimension content, double allocatedWidth, double allocatedHeight) {

        ClientLayout layout = settings.getLayout();

        if (layout != ClientLayout.LANDSCAPE && layout != ClientLayout.WIDE) {
            return new Rectangle(content);
        }

        int width = (int) allocatedWidth;
        int height = (int) allocatedHeight;

        if (settings.getDividerScale() != null) {
            width = (int) Math.round(allocatedWidth);
            height = (int) Math.round(allocatedHeight);
        }

        int x = (content.width - width) / 2;

        return new Rectangle(x, 0, width, height);
    }

    public Dimension minimumContentSize(LayoutSettings settings) {
        ReferenceSize reference = referenceContentSize(settings);

        return new Dimension(
                (int) (reference.width * MINIMUM_VIEWPORT_FRACTION),
                (int) (reference.height * MINIMUM_VIEWPORT_FRACTION));
    }

    public Dimension defaultContentSize(LayoutSettings settings) {
        ReferenceSize reference = referenceContentSize(settings);

        return new Dimension(
                (int) Math.ceil(reference.width),
                (int) Math.ceil(reference.height));
    }

    private ReferenceSize referenceContentSize(LayoutSettings settings) {
        ClientLayout layout = settings.getLayout();

        return LayoutAreas.referenceContentSize(
                settings,
                Component.SIDEBAR.dimension(layout),
                Component.FIELD.dimension(layout),
                Component.SCORE_BOARD.dimension(layout),
                Component.LOG.dimension(layout),
                Component.CHAT.dimension(layout));
    }

    private Dimension scale(Dimension dimension, double scale) {
        return new Dimension(
                (int) (dimension.width * scale),
                (int) (dimension.height * scale));
    }

    public DividerAdjustment dividerAdjustment(LayoutSettings settings,
            ClientLayoutResult current, int delta, int maximumViewportWidth) {

        ClientLayout layout = settings.getLayout();

        if (delta == 0 || maximumViewportWidth <= 0
                || (layout != ClientLayout.LANDSCAPE
                && layout != ClientLayout.WIDE)) {
            return null;
        }

        Dimension sidebar = Component.SIDEBAR.dimension(layout);
        Dimension pitch = Component.FIELD.dimension(layout);
        Dimension score = Component.SCORE_BOARD.dimension(layout);
        Dimension log = Component.LOG.dimension(layout);
        Dimension chat = Component.CHAT.dimension(layout);

        double viewportScale = current.viewportScale();
        double guiScale = current.runtimeGuiScale();
        double aspectRatio = (double) pitch.width / pitch.height;

        double reservedRailWidth = LayoutAreas.manualRailReservation(
                settings, sidebar, guiScale, viewportScale);

        // Requested pitch height.
        double currentHeight = pitch.height * current.pitchScale();
        double requestedHeight = currentHeight + delta;

        // Physical limits.
        double minimumReferenceWidth =
                pitch.width * MINIMUM_DIVIDER_SCALE + 2 * sidebar.width;

        double minimumHeight = (minimumReferenceWidth * viewportScale
                - 2 * reservedRailWidth) / aspectRatio;

        double verticalLimit = LayoutAreas.manualPitchHeightLimit(
                current.layoutBounds().height, score, log, chat, guiScale);

        double horizontalLimit = (maximumViewportWidth
                - 2 * reservedRailWidth) / aspectRatio;

        double maximumHeight = Math.min(verticalLimit, horizontalLimit);

        if (minimumHeight > maximumHeight) {
            return null;
        }

        double targetHeight = Math.max(minimumHeight,
                Math.min(maximumHeight, requestedHeight));

        // Never accept a displacement larger than requested
        // or in the opposite direction.
        if (targetHeight == currentHeight
                || targetHeight < Math.min(currentHeight, requestedHeight)
                || targetHeight > Math.max(currentHeight, requestedHeight)) {
            return null;
        }

        // Invert the pitch-fitting equation.
        double requiredWidth = aspectRatio * targetHeight
                + 2 * reservedRailWidth;

        double referenceWidth = requiredWidth / viewportScale;

        double dividerScale = (referenceWidth - 2 * sidebar.width)
                / pitch.width;

        // Coordinate the viewport width.
        Dimension viewport = current.contentSize();

        ReferenceSize reference = LayoutAreas.referenceContentSize(
                settings, sidebar, pitch, score, log, chat);

        boolean heightLimited =
                viewportScale == viewport.height / reference.height;

        int targetWidth;

        if (heightLimited) {
            targetWidth = (int) Math.ceil(requiredWidth);

            boolean hasSurplus =
                    viewport.width > Math.ceil(reference.width * viewportScale);

            if (hasSurplus) {
                targetWidth = Math.max(viewport.width, targetWidth);
            }
        } else {
            targetWidth = (int) Math.round(requiredWidth);
        }

        targetWidth = Math.min(targetWidth, maximumViewportWidth);

        return new DividerAdjustment(dividerScale, targetWidth);
    }

    public static final class DividerAdjustment {

        private final double dividerScale;
        private final int viewportWidth;

        private DividerAdjustment(double dividerScale, int viewportWidth) {
            this.dividerScale = dividerScale;
            this.viewportWidth = viewportWidth;
        }

        public double dividerScale() {
            return dividerScale;
        }

        public int viewportWidth() {
            return viewportWidth;
        }
    }
}