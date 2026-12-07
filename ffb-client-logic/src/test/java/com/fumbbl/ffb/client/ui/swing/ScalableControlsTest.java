package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UiDimensionProvider;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ScalableControlsTest {

	@Test
	void buttonScalingDoesNotAccumulate() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));

			JButton button = new JButton(provider, "Confirm");
			Font reference = button.getReferenceFont();

			provider.setRuntimeGuiScale(0.5);
			button.updateScale();
			assertEquals(reference.getSize() / 2, button.getFont().getSize());

			button.updateScale();
			assertEquals(reference.getSize() / 2, button.getFont().getSize());

			provider.setRuntimeGuiScale(1.5);
			button.updateScale();
			assertEquals((int) (reference.getSize() * 1.5), button.getFont().getSize());

			provider.setRuntimeGuiScale(1.0);
			button.updateScale();
			assertEquals(reference.getSize(), button.getFont().getSize());
			assertEquals(reference, button.getReferenceFont());
			assertEquals("Confirm", button.getText());
		});
	}

	@Test
	void labelPreservesCustomReferenceFont() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 0.5));

			JLabel label = new JLabel(provider, "Available Gold");
			Font reference = new Font(Font.SANS_SERIF, Font.BOLD, 16);

			label.setReferenceFont(reference);
			assertEquals(8, label.getFont().getSize());
			assertEquals(Font.BOLD, label.getFont().getStyle());

			provider.setRuntimeGuiScale(1.5);
			label.updateScale();
			assertEquals(24, label.getFont().getSize());

			provider.setRuntimeGuiScale(1.0);
			label.updateScale();
			assertEquals(16, label.getFont().getSize());
			assertEquals(Font.BOLD, label.getFont().getStyle());
			assertEquals(reference.getFamily(), label.getFont().getFamily());
			assertEquals(reference, label.getReferenceFont());
			assertEquals("Available Gold", label.getText());
		});
	}

	@Test
	void labelAndButtonRescaleIconsWithoutAccumulatingChanges() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));
			BufferedImage source = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
			int[] sourcePixels = {
					Color.RED.getRGB(), Color.BLUE.getRGB(), Color.WHITE.getRGB(), Color.BLACK.getRGB(),
					Color.GREEN.getRGB(), Color.YELLOW.getRGB(), Color.BLACK.getRGB(), Color.WHITE.getRGB()
			};
			source.setRGB(0, 0, 4, 2, sourcePixels, 0, 4);
			ScalableIcon icon = new ScalableIcon(() -> provider.scaleImage(source));
			JLabel label = new JLabel(provider, icon);
			JButton button = new JButton(provider, icon);

			for (double scale : new double[] { 0.5, 0.5, 1.5, 1.5, 1.0 }) {
				provider.setRuntimeGuiScale(scale);
				int[] expectedPixels = scale == 1.0
						? sourcePixels
						: iconPixels(new ImageIcon(provider.scaleImage(source)));

				label.updateScale();
				button.updateScale();

				int width = (int) (4 * scale);
				int height = (int) (2 * scale);
				assertEquals(width, label.getIcon().getIconWidth(), "Label at " + scale);
				assertEquals(height, label.getIcon().getIconHeight(), "Label at " + scale);
				assertArrayEquals(expectedPixels, iconPixels(label.getIcon()), "Label at " + scale);
				assertEquals(width, button.getIcon().getIconWidth(), "Button at " + scale);
				assertEquals(height, button.getIcon().getIconHeight(), "Button at " + scale);
				assertArrayEquals(expectedPixels, iconPixels(button.getIcon()), "Button at " + scale);
			}
		});
	}

	@Test
	void labelAndButtonReplaceScalableIconsWithoutChangingTheOriginal() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));
			BufferedImage source = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
			source.setRGB(0, 0, Color.RED.getRGB());
			ScalableIcon original = new ScalableIcon(() -> provider.scaleImage(source));
			JLabel label = new JLabel(provider, original);
			JButton button = new JButton(provider, original);
			int[] originalPixels = iconPixels(original);

			provider.setRuntimeGuiScale(1.5);
			label.updateScale();
			button.updateScale();

			assertNotSame(original, label.getIcon());
			assertNotSame(original, button.getIcon());
			assertEquals(4, original.getIconWidth());
			assertEquals(2, original.getIconHeight());
			assertArrayEquals(originalPixels, iconPixels(original));
		});
	}

	@Test
	void labelAndButtonPreserveOrdinaryIconsDuringScaling() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));
			ImageIcon icon = new ImageIcon(new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB));
			JLabel label = new JLabel(provider, icon);
			JButton button = new JButton(provider, icon);

			provider.setRuntimeGuiScale(1.5);
			label.updateScale();
			button.updateScale();

			assertSame(icon, label.getIcon());
			assertSame(icon, button.getIcon());
			assertEquals(4, icon.getIconWidth());
			assertEquals(2, icon.getIconHeight());
		});
	}

	@Test
	void labelAndButtonScaleFontsWithoutIcons() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));
			JLabel label = new JLabel(provider, "Available Gold");
			JButton button = new JButton(provider, "Confirm");
			int labelFontSize = label.getFont().getSize();
			int buttonFontSize = button.getFont().getSize();

			for (double scale : new double[] { 0.5, 1.5, 1.0 }) {
				provider.setRuntimeGuiScale(scale);
				label.updateScale();
				button.updateScale();

				assertEquals((int) (labelFontSize * scale), label.getFont().getSize());
				assertEquals((int) (buttonFontSize * scale), button.getFont().getSize());
				assertNull(label.getIcon());
				assertNull(button.getIcon());
			}
		});
	}

	@Test
	void labelAndButtonKeepAnOrdinaryReplacementIconDuringScaling() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));
			BufferedImage source = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
			ScalableIcon scalable = new ScalableIcon(() -> provider.scaleImage(source));
			JLabel label = new JLabel(provider, scalable);
			JButton button = new JButton(provider, scalable);

			provider.setRuntimeGuiScale(1.5);
			label.updateScale();
			button.updateScale();
			ImageIcon replacement = new ImageIcon(new BufferedImage(3, 3, BufferedImage.TYPE_INT_ARGB));
			label.setIcon(replacement);
			button.setIcon(replacement);

			provider.setRuntimeGuiScale(0.5);
			label.updateScale();
			button.updateScale();

			assertSame(replacement, label.getIcon());
			assertSame(replacement, button.getIcon());
		});
	}

	@Test
	void labelAndButtonStayIconlessAfterRemovingScalableIcons() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));
			BufferedImage source = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
			ScalableIcon icon = new ScalableIcon(() -> provider.scaleImage(source));
			JLabel label = new JLabel(provider, icon);
			JButton button = new JButton(provider, icon);

			provider.setRuntimeGuiScale(1.5);
			label.updateScale();
			button.updateScale();
			label.setIcon(null);
			button.setIcon(null);

			provider.setRuntimeGuiScale(0.5);
			label.updateScale();
			button.updateScale();

			assertNull(label.getIcon());
			assertNull(button.getIcon());
		});
	}

	@Test
	void controlsScaleWithoutAccumulation() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));

			List<JComponent> controls = Arrays.asList(
					new JCheckBox(provider, "Check"),
					new JComboBox<>(provider, new String[] { "Option" }),
					new JList<>(provider, new DefaultListModel<String>()),
					new JMenu(provider, "Menu"),
					new JMenuItem(provider, "Item"),
					new JPasswordField(provider, 20),
					new JProgressBar(provider, 0, 100),
					new JRadioButton(provider, "Radio"),
					new JRadioButtonMenuItem(provider, "Option"),
					new JTabbedPane(provider),
					new JTable(provider, new DefaultTableModel()),
					new JTextField(provider, 20));

			for (JComponent control : controls) {
				Scalable scalable = (Scalable) control;
				Font reference = control.getFont();
				String name = control.getClass().getSimpleName();

				for (double scale : new double[] { 0.5, 0.5, 1.5, 1.5, 1.0 }) {
					provider.setRuntimeGuiScale(scale);
					scalable.updateScale();

					assertEquals(provider.scale(reference.getSize()),
							control.getFont().getSize(), name);
					assertEquals(reference.getStyle(),
							control.getFont().getStyle(), name);
					assertEquals(reference.getFamily(),
							control.getFont().getFamily(), name);
				}

				assertEquals(reference, control.getFont(), name);
			}
		});
	}

	@Test
	void tableHeaderScalingDoesNotAccumulate() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));

			JTable table = new JTable(provider, new DefaultTableModel());
			Font reference = table.getTableHeader().getFont();

			for (double scale : new double[] { 0.5, 0.5, 1.5, 1.5, 1.0 }) {
				provider.setRuntimeGuiScale(scale);
				table.updateScale();

				assertEquals(provider.scale(reference.getSize()),
						table.getTableHeader().getFont().getSize());
			}

			assertEquals(reference, table.getTableHeader().getFont());
		});
	}

	@Test
	void textFieldPreservesStateDuringScaling() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UiDimensionProvider provider = new UiDimensionProvider(
					new LayoutSettings(ClientLayout.LANDSCAPE, 1.0));

			JTextField field = new JTextField(provider, "Hello world");
			field.select(2, 7);

			for (double scale : new double[] { 0.5, 1.5, 1.0 }) {
				provider.setRuntimeGuiScale(scale);
				field.updateScale();

				assertEquals("Hello world", field.getText());
				assertEquals(2, field.getSelectionStart());
				assertEquals(7, field.getSelectionEnd());
			}
		});
	}

	private int[] iconPixels(Icon icon) {
		int width = icon.getIconWidth();
		int height = icon.getIconHeight();
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try {
			icon.paintIcon(null, graphics, 0, 0);
		} finally {
			graphics.dispose();
		}
		return image.getRGB(0, 0, width, height, null, 0, width);
	}
}
