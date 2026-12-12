package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.ui.swing.ScalableIcon;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.bb2025.InducementCollection;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DialogUseApothecaryTest {

	private final InducementType pastries = new InducementCollection().getTypes().stream()
		.filter(type -> "bretonnianPastries".equals(type.getName()))
		.findFirst()
		.orElseThrow(() -> new AssertionError("bretonnianPastries missing from BB2025 inducements"));

	@Test
	void dialogWithoutPastriesKeepsItsButtons() {
		assertEquals(Arrays.asList("Yes", "No"), buttonTexts(dialog(Collections.singletonList(ApothecaryType.TEAM), null)));
		assertEquals(Arrays.asList("Team Apothecary", "Plague Doctor", "None"),
			buttonTexts(dialog(Arrays.asList(ApothecaryType.TEAM, ApothecaryType.PLAGUE), null)));
	}

	@Test
	void pastriesOnTheirOwnAreTheFirstChoice() {
		DialogUseApothecary dialog = dialog(Collections.emptyList(), pastries);
		assertEquals(Arrays.asList("Bretonnian Pastries", "None"), buttonTexts(dialog));

		IDialogCloseListener listener = listen(dialog);
		release(dialog, KeyEvent.VK_B);

		verify(listener).dialogClosed(dialog);
		assertTrue(dialog.isPastriesChosen());
		assertFalse(dialog.isApothecaryUsed());
	}

	@Test
	void pastriesFollowASingleApothecary() {
		DialogUseApothecary dialog = dialog(Collections.singletonList(ApothecaryType.TEAM), pastries);
		assertEquals(Arrays.asList("Team Apothecary", "Bretonnian Pastries", "None"), buttonTexts(dialog));

		listen(dialog);
		click(dialog, "Bretonnian Pastries");

		assertTrue(dialog.isPastriesChosen());
		assertFalse(dialog.isApothecaryUsed());
		assertNull(dialog.getChosenApothecaryType());
	}

	@Test
	void apothecaryCanStillBeChosenNextToThePastries() {
		DialogUseApothecary dialog = dialog(Arrays.asList(ApothecaryType.TEAM, ApothecaryType.PLAGUE), pastries);
		assertEquals(Arrays.asList("Team Apothecary", "Plague Doctor", "Bretonnian Pastries", "None"),
			buttonTexts(dialog));

		listen(dialog);
		click(dialog, "Plague Doctor");

		assertFalse(dialog.isPastriesChosen());
		assertTrue(dialog.isApothecaryUsed());
		assertEquals(ApothecaryType.PLAGUE, dialog.getChosenApothecaryType());
	}

	@Test
	void noneDeclinesApothecaryAndPastries() {
		DialogUseApothecary dialog = dialog(Collections.singletonList(ApothecaryType.TEAM), pastries);
		listen(dialog);

		release(dialog, KeyEvent.VK_N);

		assertFalse(dialog.isPastriesChosen());
		assertFalse(dialog.isApothecaryUsed());
	}

	private DialogUseApothecary dialog(List<ApothecaryType> types, InducementType inducementType) {
		FantasyFootballClient client = mock(FantasyFootballClient.class, RETURNS_DEEP_STUBS);
		UserInterface window = client.getUserInterface();
		PitchViewport viewport = new PitchViewport(ClientLayout.LANDSCAPE);
		when(window.getPitchViewport()).thenReturn(viewport);
		when(window.getPitchDimensionProvider()).thenReturn(new PitchDimensionProvider(viewport));
		when(window.getLayoutBounds()).thenReturn(new Rectangle(0, 0, 800, 600));
		when(window.getIconCache().getScalableIconByProperty(any(), any()))
			.thenReturn(new ScalableIcon(() -> new BufferedImage(30, 30, BufferedImage.TYPE_INT_ARGB)));
		DialogUseApothecaryParameter parameter = new DialogUseApothecaryParameter("player",
			new PlayerState(PlayerState.KNOCKED_OUT), null, types, inducementType);
		return spy(DialogUseApothecary.create(client, parameter));
	}

	private IDialogCloseListener listen(DialogUseApothecary dialog) {
		IDialogCloseListener listener = mock(IDialogCloseListener.class);
		doReturn(listener).when(dialog).getCloseListener();
		return listener;
	}

	private void release(DialogUseApothecary dialog, int key) {
		dialog.keyReleased(new KeyEvent(dialog, KeyEvent.KEY_RELEASED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
	}

	private void click(DialogUseApothecary dialog, String text) {
		AbstractButton button = buttons(dialog.getContentPane()).stream()
			.filter(candidate -> text.equals(candidate.getText()))
			.findFirst()
			.orElseThrow(() -> new AssertionError("No button " + text));
		dialog.actionPerformed(new ActionEvent(button, ActionEvent.ACTION_PERFORMED, text));
	}

	private List<String> buttonTexts(DialogUseApothecary dialog) {
		List<String> texts = new ArrayList<>();
		buttons(dialog.getContentPane()).forEach(button -> texts.add(button.getText()));
		return texts;
	}

	private List<AbstractButton> buttons(Container container) {
		List<AbstractButton> buttons = new ArrayList<>();
		for (Component component : container.getComponents()) {
			if (component instanceof AbstractButton) {
				buttons.add((AbstractButton) component);
			} else if (component instanceof Container) {
				buttons.addAll(buttons((Container) component));
			}
		}
		return buttons;
	}
}
