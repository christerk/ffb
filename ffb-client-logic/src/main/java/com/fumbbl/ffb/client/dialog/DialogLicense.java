package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.dialog.DialogId;

import javax.swing.*;
import javax.swing.event.InternalFrameEvent;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;


/**
 * Dialog for displaying the full license text of a credit entry.
 *
 * Loads a bundled license resource into a scrollable text area and
 * shows it with monospace font scaling.
 *
 * @author Garcangel
 */
public class DialogLicense extends Dialog {

	private final JTextArea textArea;
	private final JScrollPane scrollPane;

	public DialogLicense(FantasyFootballClient client, CreditEntry entry) {
		super(client, entry.name + " License", true);

		textArea = new JTextArea(loadLicense(entry.licenseResource));
		textArea.setEditable(false);

		scrollPane = new JScrollPane(textArea);

		getContentPane().setLayout(new BorderLayout());
		getContentPane().add(scrollPane, BorderLayout.CENTER);

		pack();
		positionDialog();
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
	}

	private String loadLicense(String resourcePath) {
		try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
			if (is == null) {
				return "License file not found: " + resourcePath;
			}
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
				return reader.lines().collect(Collectors.joining("\n"));
			}
		} catch (Exception e) {
			return "Error loading license: " + e.getMessage();
		}
	}

	public DialogId getId() {
		return DialogId.CREDITS_LICENSE;
	}

	public void internalFrameClosing(InternalFrameEvent pE) {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	@Override
	protected boolean centerOnLayout() {
		return true;
	}

	@Override
	public void pack() {
		DimensionProvider dimensionProvider = getClient().getUserInterface().getUiDimensionProvider();

		textArea.setFont(new Font("Monospaced", Font.PLAIN, dimensionProvider.scale(10)));

		scrollPane.setPreferredSize(new Dimension(
				dimensionProvider.scale(500),
				dimensionProvider.scale(400)));

		super.pack();
	}
}
