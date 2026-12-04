package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import org.junit.jupiter.api.Test;

import javax.swing.JDesktopPane;
import javax.swing.JButton;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DialogScalingFactorTest {
	@Test
	void guiSliderUsesFixedRangeFrom25To100Percent() throws Exception {
		UserInterface window = mock(UserInterface.class);
		SwingUtilities.invokeAndWait(() -> {
			DialogScalingFactor dialog = dialog(window);
			List<JSlider> sliders = sliders(dialog);
			assertEquals(1, sliders.size());
			JSlider slider = sliders.get(0);
			assertEquals(5, slider.getMinimum());
			assertEquals(20, slider.getMaximum());
			assertEquals(20, slider.getValue());
			dialog.hideDialog();
		});
	}

	@Test
	void cancelRestoresGuiAfterPreviewAndPreservesAnInterveningManualResize() throws Exception {
		UserInterface window = mock(UserInterface.class);
		DialogScalingFactor[] dialog = new DialogScalingFactor[1];
		CountDownLatch previewed = new CountDownLatch(1);
		doAnswer(call -> {
			previewed.countDown();
			return null;
		}).when(window).previewGuiScale(0.7);
		SwingUtilities.invokeAndWait(() -> {
			dialog[0] = dialog(window);
			sliders(dialog[0]).get(0).setValue(14);
		});
		assertTrue(previewed.await(5, TimeUnit.SECONDS));
		SwingUtilities.invokeAndWait(() -> {
			window.getDesktop().setSize(950, 700);
			dialog[0].hideDialog();
			assertNull(dialog[0].getConfirmedGuiScale());
			assertEquals(new Dimension(950, 700), window.getDesktop().getSize());
		});

		verify(window).previewGuiScale(0.7);
		verify(window).previewGuiScale(1.0);
		verify(window, never()).setSize(anyInt(), anyInt());
		verify(window, never()).setBounds(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	void confirmAppliesPendingValueAndKeepsItOnClose() throws Exception {
		UserInterface window = mock(UserInterface.class);
		SwingUtilities.invokeAndWait(() -> {
			DialogScalingFactor dialog = dialog(window);
			sliders(dialog).get(0).setValue(15);
			button(dialog, "Confirm").doClick(0);
			assertEquals(0.75, dialog.getConfirmedGuiScale());
			dialog.hideDialog();
		});
		verify(window).previewGuiScale(0.75);
		verify(window, never()).previewGuiScale(1.0);
		verify(window, never()).setSize(anyInt(), anyInt());
		verify(window, never()).setBounds(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	void closingWithoutAChangeDoesNotPreviewOrConfirm() throws Exception {
		UserInterface window = mock(UserInterface.class);
		SwingUtilities.invokeAndWait(() -> {
			DialogScalingFactor dialog = dialog(window);
			button(dialog, "Confirm").doClick(0);
			assertNull(dialog.getConfirmedGuiScale());
			dialog.hideDialog();
		});
		verify(window, never()).previewGuiScale(anyDouble());
	}

	private DialogScalingFactor dialog(UserInterface window) {
		FantasyFootballClient client = mock(FantasyFootballClient.class);
		LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0);
		JDesktopPane desktop = new JDesktopPane();
		desktop.setSize(1072, 712);
		when(client.getUserInterface()).thenReturn(window);
		when(window.getSize()).thenReturn(new Dimension(800, 600));
		when(window.getLayoutBounds()).thenReturn(new Rectangle(0, 0, 800, 600));
		when(window.getDesktop()).thenReturn(desktop);
		UiDimensionProvider dimensions = new UiDimensionProvider(settings);
		when(window.getUiDimensionProvider()).thenReturn(dimensions);
		when(window.getPitchViewport()).thenReturn(new PitchViewport(settings));
		return new DialogScalingFactor(client);
	}

	private List<JSlider> sliders(Container container) {
		List<JSlider> result = new ArrayList<>();
		for (Component component : container.getComponents()) {
			if (component instanceof JSlider) {
				result.add((JSlider) component);
			} else if (component instanceof Container) {
				result.addAll(sliders((Container) component));
			}
		}
		return result;
	}

	private JButton button(Container container, String text) {
		for (Component component : container.getComponents()) {
			if (component instanceof JButton && text.equals(((JButton) component).getText())) {
				return (JButton) component;
			}
			if (component instanceof Container) {
				JButton found = button((Container) component, text);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
