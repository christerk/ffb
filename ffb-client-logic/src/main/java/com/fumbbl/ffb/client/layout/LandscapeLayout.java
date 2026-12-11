package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;

import static com.fumbbl.ffb.client.layout.LayoutAreas.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutBox.row;
import static com.fumbbl.ffb.client.layout.LayoutBox.column;

final class LandscapeLayout extends LayoutAreas {

	private static final double MIN_LOG_HEIGHT_SCALE = 0.25;

	private final LayoutBox.Size defaultReference;

	LandscapeLayout(LayoutSettings settings) {
		super(settings);

		composition = row(
				rectangle(HOME_SIDEBAR).fillHeight().shrinkHeight(),
				column(
						proportional(FIELD),
						rectangle(SCORE).fillWidth().shrinkWidth(),
						row(
								rectangle(LOG), rectangle(CHAT)).fillWidth().fillHeight().shrinkWidth()
								.shrinkHeightTo(MIN_LOG_HEIGHT_SCALE)),
				rectangle(AWAY_SIDEBAR).fillHeight().shrinkHeight());

		double defaultWidth = composition.sizeAtProportionalScale(1, referenceGuiScale()).width;

		defaultReference = new LayoutBox.Size(defaultWidth, composition.referenceSize().height);
	}

	@Override
	protected LayoutBox.Size defaultReferenceContentSize() {
		return defaultReference;
	}

	@Override
	protected LayoutBox.Size referenceContentSize() {
		double offset = settings.getDividerOffset();
		if (offset == 0) {
			return defaultReference;
		}
		return new LayoutBox.Size(defaultReference.width + offset, defaultReference.height);
	}

	@Override
	public int prepareGuiScaleChange(LayoutAreas previous, Dimension viewport) {
		previous.resize(viewport);

		double scale = previous.viewportScale();

		resize(viewport, scale);

		if (!settings.isPreservePitchSize()) {
			return viewport.width;
		}

		LayoutBox.Size reference = referenceContentSize();
		if (viewportScale(viewport, previous.referenceContentSize()) == viewportScale(viewport, reference)) {
			return viewport.width;
		}

		return (int) Math.ceil(reference.width * scale);
	}

	private double referenceGuiScale() {
		if (settings.isPreservePitchSize()) {
			return settings.getGuiScale();
		}

		return 1;
	}

}
