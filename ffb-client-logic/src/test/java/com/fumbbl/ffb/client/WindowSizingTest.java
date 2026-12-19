package com.fumbbl.ffb.client;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.layout.WindowSizing;
import com.fumbbl.ffb.client.net.ClientCommunication;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class WindowSizingTest {
	@Test
	void configuredShortcutsDispatchToTheWindowBeforeAnyGameStateExists() {
		FantasyFootballClient client = mock(FantasyFootballClient.class);
		UserInterface window = mock(UserInterface.class);
		Map<ActionKey, String> shortcuts = new EnumMap<>(ActionKey.class);
		shortcuts.put(ActionKey.RESIZE_LARGER, "control PLUS");
		shortcuts.put(ActionKey.RESIZE_SMALLER, "control MINUS");
		shortcuts.put(ActionKey.RESIZE_RESET, "control 0");
		shortcuts.put(ActionKey.RESIZE_SMALLER2, "control PERIOD");
		shortcuts.put(ActionKey.RESIZE_LARGER2, "alt ADD");
		shortcuts.put(ActionKey.RESIZE_RESET2, "control NUMPAD0");
		shortcuts.put(ActionKey.RESIZE_SMALLER3, "alt SUBTRACT");
		shortcuts.put(ActionKey.RESIZE_LARGER3, "control ADD");
		shortcuts.put(ActionKey.RESIZE_RESET3, "control INSERT");
		shortcuts.put(ActionKey.RESIZE_SMALLER4, "control SUBTRACT");
		shortcuts.forEach((key, binding) -> when(client.getProperty(key.getProperty())).thenReturn(binding));
		JDesktopPane desktop = new JDesktopPane();
		new ActionKeyBindings(client).addWindowBindings(desktop, window);

		shortcuts.forEach((key, binding) -> {
			Object action = desktop.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(binding));
			assertEquals(key, action);
			desktop.getActionMap().get(action)
					.actionPerformed(new ActionEvent(desktop, ActionEvent.ACTION_PERFORMED, binding));
			if (key.name().startsWith("RESIZE_LARGER")) {
				verify(window).growWindow();
			} else if (key.name().startsWith("RESIZE_SMALLER")) {
				verify(window).shrinkWindow();
			} else {
				verify(window).resetWindowSize();
			}
			verifyNoMoreInteractions(window);
			clearInvocations(window);
		});
		verify(client, never()).getClientState();
	}

	@Test
	void restoresSavedWindowSize() {
		JFrame window = mock(JFrame.class);
		WindowSizing sizing = new WindowSizing(window, new JDesktopPane());

		sizing.restore("1234x567");

		verify(window).setSize(1234, 567);
	}

	@Test
	void ignoresInvalidWindowSizes() {
		JFrame window = mock(JFrame.class);
		WindowSizing sizing = new WindowSizing(window, new JDesktopPane());

		for (String malformed : new String[] { null, "0x567", "1234", "-1234x567", "99999999999x567" }) {
			sizing.restore(malformed);
		}

		verify(window, never()).setSize(anyInt(), anyInt());
	}

	@Test
	void windowSizeAndGuiScaleUseStandardPersistenceAndWindowSizeCanBeKeptLocal() {
		FantasyFootballClient client = mock(FantasyFootballClient.class, CALLS_REAL_METHODS);
		Map<CommonProperty, String> properties = new EnumMap<>(CommonProperty.class);
		properties.put(CommonProperty.SETTING_GUI_SCALE_FACTOR, "0.65");
		doAnswer(call -> properties.get(call.getArgument(0))).when(client).getProperty(any(CommonProperty.class));
		doAnswer(call -> {
			properties.put(call.getArgument(0), call.getArgument(1));
			return null;
		}).when(client).setProperty(any(CommonProperty.class), anyString());
		ClientCommunication communication = mock(ClientCommunication.class);
		doReturn(communication).when(client).getCommunication();

		doReturn(Collections.emptyList()).when(client).getLocallyStoredPropertyKeys();
		client.setProperty(CommonProperty.SETTING_WINDOW_SIZE, "1234x567");
		client.saveUserSettings(false);
		assertEquals("0.65", properties.get(CommonProperty.SETTING_GUI_SCALE_FACTOR));
		verify(client).setPref(CommonProperty.SETTING_WINDOW_SIZE.getKey(), "1234x567");
		verify(communication)
				.sendUserSettings(argThat(names -> Arrays.asList(names).contains(CommonProperty.SETTING_GUI_SCALE_FACTOR)
						&& Arrays.asList(names).contains(CommonProperty.SETTING_WINDOW_SIZE)), any(String[].class));

		doReturn(Collections.singletonList(CommonProperty.SETTING_WINDOW_SIZE)).when(client).getLocallyStoredPropertyKeys();
		client.setProperty(CommonProperty.SETTING_GUI_SCALE_FACTOR, "0.8");
		client.saveUserSettings(false);
		verify(client).setPref(CommonProperty.SETTING_GUI_SCALE_FACTOR.getKey(), "0.8");
		verify(client, times(2)).setPref(CommonProperty.SETTING_WINDOW_SIZE.getKey(), "1234x567");
		verify(communication)
				.sendUserSettings(argThat(names -> Arrays.asList(names).contains(CommonProperty.SETTING_GUI_SCALE_FACTOR)
						&& !Arrays.asList(names).contains(CommonProperty.SETTING_WINDOW_SIZE)), any(String[].class));
	}
}
