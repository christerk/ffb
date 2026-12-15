package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.layer.FieldLayer;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.function.Function;

/**
 * @author Kalimar
 */
public class AnimationFrame {

	private final String fIconProperty1;
	private final float fAlpha1;
	private final double fScaleX1;
	private final double fScaleY1;
	private final Function<DimensionProvider, BufferedImage> firstIconSource;
	private final String fIconProperty2;
	private final float fAlpha2;
	private final double fScaleX2;
	private final double fScaleY2;
	private final Function<DimensionProvider, BufferedImage> secondIconSource;
	private final int fTime;
	private final SoundId fSound;

	private FieldLayer fFieldLayer;
	private Rectangle fUpdatedArea;

	public AnimationFrame(String pIconProperty, float pAlpha, int pTime) {
		this(pIconProperty, pAlpha, 1.0, 1.0, null, 1.0f, 1.0, 1.0, pTime, null);
	}

	public AnimationFrame(String pIconProperty, float pAlpha, int pTime, SoundId pSound) {
		this(pIconProperty, pAlpha, 1.0, 1.0, null, 1.0f, 1.0, 1.0, pTime, pSound);
	}

	public AnimationFrame(String pIconProperty, float pAlpha, double pScale, int pTime) {
		this(pIconProperty, pAlpha, pScale, pScale, null, 1.0f, 1.0, 1.0, pTime, null);
	}

	public AnimationFrame(String pIconProperty, float pAlpha, double pScale, int pTime, SoundId pSound) {
		this(pIconProperty, pAlpha, pScale, pScale, null, 1.0f, 1.0, 1.0, pTime, pSound);
	}

	public AnimationFrame(String pIconProperty, float pAlpha, double pScaleX, double pScaleY, int pTime) {
		this(pIconProperty, pAlpha, pScaleX, pScaleY, null, 1.0f, 1.0, 1.0, pTime, null);
	}

	public AnimationFrame(Function<DimensionProvider, BufferedImage> icon, float pAlpha, double pScaleX, double pScaleY, int pTime) {
		this(null, icon, pAlpha, pScaleX, pScaleY, null, null, 1.0f, 1.0, 1.0, pTime, null);
	}

	public AnimationFrame(String pIconProperty1, float pAlpha1, String pIconProperty2, float pAlpha2, int pTime) {
		this(pIconProperty1, pAlpha1, 1.0, 1.0, pIconProperty2, pAlpha2, 1.0, 1.0, pTime, null);
	}

	public AnimationFrame(String pIconProperty1, float pAlpha1, double pScaleX1, double pScaleY1, String pIconProperty2,
												float pAlpha2, double pScaleX2, double pScaleY2, int pTime, SoundId pSound) {
		this(pIconProperty1, null, pAlpha1, pScaleX1, pScaleY1, pIconProperty2, null, pAlpha2, pScaleX2, pScaleY2, pTime, pSound);
	}

	public AnimationFrame(String pIconProperty1, float pAlpha1, double scale1,
												Function<DimensionProvider, BufferedImage> icon2, float pAlpha2, double scale2, int pTime) {
		this(pIconProperty1, pAlpha1, scale1, icon2, pAlpha2, scale2, pTime, null);
	}

	public AnimationFrame(String pIconProperty1, float pAlpha1, double scale1,
												Function<DimensionProvider, BufferedImage> icon2, float pAlpha2, double scale2, int pTime, SoundId pSound) {
		this(pIconProperty1, null, pAlpha1, scale1, scale1, null, icon2, pAlpha2, scale2, scale2, pTime, pSound);
	}

	private AnimationFrame(String iconProperty1, Function<DimensionProvider, BufferedImage> firstIconSource,
												float pAlpha1, double pScaleX1, double pScaleY1,
												String iconProperty2, Function<DimensionProvider, BufferedImage> secondIconSource,
												float pAlpha2, double pScaleX2, double pScaleY2, int pTime, SoundId pSound) {
		fIconProperty1 = iconProperty1;
		this.firstIconSource = firstIconSource;
		fAlpha1 = pAlpha1;
		fScaleX1 = pScaleX1;
		fScaleY1 = pScaleY1;
		fIconProperty2 = iconProperty2;
		this.secondIconSource = secondIconSource;
		fAlpha2 = pAlpha2;
		fScaleX2 = pScaleX2;
		fScaleY2 = pScaleY2;
		fTime = pTime;
		fSound = pSound;
	}

	public int getTime() {
		return fTime;
	}

	public SoundId getSound() {
		return fSound;
	}

	public void drawCenteredAndScaled(FieldLayer pFieldLayer, int pX, int pY) {
		drawCenteredAndScaled(pFieldLayer, pX, pY, 1.0);
	}

	public void drawCenteredAndScaled(FieldLayer pFieldLayer, int pX, int pY, double scale) {
		fFieldLayer = pFieldLayer;
		fUpdatedArea = null;
		UserInterface userInterface = pFieldLayer.getClient().getUserInterface();
		BufferedImage icon1 = getIcon(userInterface, fIconProperty1, firstIconSource);
		BufferedImage icon2 = getIcon(userInterface, fIconProperty2, secondIconSource);
		addUpdatedArea(fFieldLayer.drawCenteredAndScaled(icon1, pX, pY, fAlpha1, fScaleX1 * scale, fScaleY1 * scale));
		addUpdatedArea(fFieldLayer.drawCenteredAndScaled(icon2, pX, pY, fAlpha2, fScaleX2 * scale, fScaleY2 * scale));
	}

	public void draw(FieldLayer pFieldLayer, FieldCoordinate pCoordinate) {
		fFieldLayer = pFieldLayer;
		fUpdatedArea = null;
		UserInterface userInterface = pFieldLayer.getClient().getUserInterface();
		BufferedImage icon1 = getIcon(userInterface, fIconProperty1, firstIconSource);
		BufferedImage icon2 = getIcon(userInterface, fIconProperty2, secondIconSource);
		addUpdatedArea(fFieldLayer.draw(icon1, pCoordinate, fAlpha1));
		addUpdatedArea(fFieldLayer.draw(icon2, pCoordinate, fAlpha2));
	}

	public void clear() {
		if ((fFieldLayer != null) && (fUpdatedArea != null)) {
			fFieldLayer.clear(fUpdatedArea, true);
			fUpdatedArea = null;
		}
	}

	private BufferedImage getIcon(UserInterface userInterface, String iconProperty,
												Function<DimensionProvider, BufferedImage> iconSource) {
		DimensionProvider dimensionProvider = userInterface.getPitchDimensionProvider();
		return iconSource != null ? iconSource.apply(dimensionProvider)
			: userInterface.getIconCache().getIconByProperty(iconProperty, dimensionProvider);
	}

	private void addUpdatedArea(Rectangle pRectangle) {
		if (pRectangle == null) {
			return;
		}
		if (fUpdatedArea != null) {
			fUpdatedArea.add(pRectangle);
		} else {
			fUpdatedArea = pRectangle;
		}
	}

}
