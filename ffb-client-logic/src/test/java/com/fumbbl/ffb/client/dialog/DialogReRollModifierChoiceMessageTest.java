package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ReRollProperty;
import com.fumbbl.ffb.ReRolledAction;
import com.fumbbl.ffb.ReRolledActions;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.dialog.DialogReRollModifierChoiceParameter;
import com.fumbbl.ffb.factory.SkillFactory;

import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogReRollModifierChoiceMessageTest {

	@Test
	void namesTheDodgeRoll() {
		assertMessage(ReRolledActions.DODGE, "Dodge: You rolled a 2 and needed 4+ to succeed.");
	}

	@Test
	void namesThePickUpRoll() {
		assertMessage(ReRolledActions.PICK_UP, "Pick Up: You rolled a 2 and needed 4+ to succeed.");
	}

	private void assertMessage(ReRolledAction action, String expected) {
		FantasyFootballClient client = mock(FantasyFootballClient.class, RETURNS_DEEP_STUBS);
		when(client.getUserInterface().getPitchDimensionProvider()).thenReturn(
			new PitchDimensionProvider(new LayoutSettings(ClientLayout.LANDSCAPE, 1.0)));
		when(client.getUserInterface().getIconCache().getIconByProperty(any(), any()))
			.thenReturn(new BufferedImage(30, 30, BufferedImage.TYPE_INT_ARGB));
		SkillFactory skillFactory = mock(SkillFactory.class);
		when(client.getGame().getRules().getSkillFactory()).thenReturn(skillFactory);

		DialogReRollModifierChoiceParameter parameter = new DialogReRollModifierChoiceParameter(
			"player", action, 4, 2, Collections.emptyList(), Collections.emptyList(),
			Collections.singletonList(ReRollProperty.TRR), false, null, null, null, Collections.emptyList());

		List<String> texts = new ArrayList<>();
		collectLabels(new DialogReRollModifierChoice(client, parameter), texts);

		assertTrue(texts.contains(expected), () -> "Expected '" + expected + "' in " + texts);
	}

	private void collectLabels(Container container, List<String> texts) {
		for (Component component : container.getComponents()) {
			if (component instanceof JLabel) {
				texts.add(((JLabel) component).getText());
			}
			if (component instanceof Container) {
				collectLabels((Container) component, texts);
			}
		}
	}
}
