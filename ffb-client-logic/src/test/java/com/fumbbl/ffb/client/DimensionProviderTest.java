package com.fumbbl.ffb.client;

import org.junit.jupiter.api.Test;

import java.awt.Transparency;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ComponentColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.WritableRaster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DimensionProviderTest {

	private static final int OPAQUE_RED = 0xFFCC3311;

	@Test
	void scaleImageReturnsSameImageAtScaleOne() {
		BufferedImage image = createImage(BufferedImage.TYPE_4BYTE_ABGR);

		assertSame(image, provider(1.0).scaleImage(image));
	}

	@Test
	void scaleImageKeepsContentOfRgbaPng() {
		assertScaledContent(createImage(BufferedImage.TYPE_4BYTE_ABGR), 1.25);
	}

	@Test
	void scaleImageKeepsContentOfSixteenBitRgbaPng() {
		assertScaledContent(createCustomImage(ColorSpace.CS_sRGB, DataBuffer.TYPE_USHORT), 1.25);
	}

	@Test
	void scaleImageKeepsContentOfGrayAlphaPng() {
		assertScaledContent(createCustomImage(ColorSpace.CS_GRAY, DataBuffer.TYPE_BYTE), 1.25);
	}

	@Test
	void scaleImageKeepsContentWhenScaledSizeIsFractional() {
		assertScaledContent(createImage(BufferedImage.TYPE_4BYTE_ABGR), 1.1);
	}

	private void assertScaledContent(BufferedImage image, double scale) {
		BufferedImage scaled = provider(scale).scaleImage(image);

		assertEquals((int) (image.getWidth() * scale), scaled.getWidth());
		assertEquals((int) (image.getHeight() * scale), scaled.getHeight());
		assertEquals(0xFF, scaled.getRGB(scaled.getWidth() / 2, scaled.getHeight() / 2) >>> 24);
	}

	private UiDimensionProvider provider(double scale) {
		return new UiDimensionProvider(new LayoutSettings(ClientLayout.LANDSCAPE, scale));
	}

	private BufferedImage createImage(int type) {
		return fill(new BufferedImage(20, 30, type));
	}

	private BufferedImage createCustomImage(int colorSpace, int dataType) {
		ComponentColorModel colorModel = new ComponentColorModel(ColorSpace.getInstance(colorSpace), true, false,
			Transparency.TRANSLUCENT, dataType);
		WritableRaster raster = colorModel.createCompatibleWritableRaster(20, 30);
		return fill(new BufferedImage(colorModel, raster, false, null));
	}

	private BufferedImage fill(BufferedImage image) {
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				image.setRGB(x, y, OPAQUE_RED);
			}
		}
		return image;
	}
}
