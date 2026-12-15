package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;

import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutCalculator.row;
import static com.fumbbl.ffb.client.layout.LayoutCalculator.column;

final class LandscapeLayout extends ClientLayoutManager {

	private static final double MIN_LOG_HEIGHT_SCALE = 0.25;

	private final LayoutCalculator.Size defaultReference;

	LandscapeLayout(LayoutSettings settings) {
		super(settings);

		composition = row(
				rectangle(HOME_SIDEBAR).fillHeight().shrinkHeight(),
				column(
						pitch(),
						rectangle(SCORE).fillWidth().shrinkWidth(),
						row(
								rectangle(LOG), rectangle(CHAT)).fillWidth().fillHeight().shrinkWidth()
								.shrinkHeightTo(MIN_LOG_HEIGHT_SCALE)),
				rectangle(AWAY_SIDEBAR).fillHeight().shrinkHeight());

		double defaultWidth = composition.sizeAtProportionalScale(1, referenceGuiScale()).width;

		defaultReference = new LayoutCalculator.Size(defaultWidth, composition.referenceSize().height);
	}

	@Override
	protected LayoutCalculator.Size defaultReferenceContentSize() {
		return defaultReference;
	}

	@Override
	protected LayoutCalculator.Size referenceContentSize() {
		double offset = getDividerOffset();
		if (offset == 0) {
			return defaultReference;
		}
		return new LayoutCalculator.Size(defaultReference.width + offset, defaultReference.height);
	}

	@Override
	public CommonProperty getDividerOffsetProperty() {
		if (settings.getLayout() == ClientLayout.WIDE) {
			return CommonProperty.SETTING_WIDE_DIVIDER_OFFSET;
		}

		return CommonProperty.SETTING_LANDSCAPE_DIVIDER_OFFSET;
	}

	@Override
	public int prepareGuiScaleChange(ClientLayoutManager previous, Dimension viewport) {
		previous.resize(viewport);

		double scale = previous.viewportScale();

		resize(viewport, scale);

		if (!settings.isPreservePitchSize()) {
			return viewport.width;
		}

		LayoutCalculator.Size reference = referenceContentSize();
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
