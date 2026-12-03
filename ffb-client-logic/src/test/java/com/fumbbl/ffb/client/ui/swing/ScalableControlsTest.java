package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UiDimensionProvider;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.Font;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}