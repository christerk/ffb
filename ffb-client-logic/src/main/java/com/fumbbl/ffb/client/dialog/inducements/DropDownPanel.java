package com.fumbbl.ffb.client.dialog.inducements;

import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.ui.swing.JComboBox;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.inducement.InducementType;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class DropDownPanel extends JPanel implements ActionListener {

	private static final long serialVersionUID = -1914526447650181630L;
	private final int fMax;
	private final int fCost;
	private final JComboBox<String> fBox;
	private final ActionListener fActionListener;
	private int fAmountSelected = 0;
	private boolean fHandleEvents = true;
	private final InducementType fInducementType;

	public DropDownPanel(DimensionProvider dimensionProvider, InducementType pInducementType, int pMax, String pText, int pCost, ActionListener pListener,
											 int pAvailableGold) {
		super();
		fInducementType = pInducementType;
		fMax = pMax;
		fCost = pCost;
		boolean fAvailable = pMax != 0;
		fActionListener = pListener;

		List<String> anzahl = new ArrayList<>();
		for (int i = 0; i <= fMax && i * fCost <= pAvailableGold; i++) {
			anzahl.add(Integer.toString(i));
		}
		fBox = new JComboBox<>(dimensionProvider, anzahl.toArray(new String[0]));
		// Use BasicComboBoxUI to scale the arrow with the font and prevent clipping of the selected value.
		fBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI());
		fBox.setSelectedIndex(0);
		fBox.addActionListener(pListener);
		fBox.setEnabled(fAvailable);
		fBox.addActionListener(this);

		setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
		add(fBox);
		add(Box.createHorizontalStrut(10));
		JLabel label = new JLabel(dimensionProvider,
			pText + " (Max: " + fMax + "  " + formatGold(fCost) + " Gold" + (pMax > 1 ? " each)" : ")"));
		add(label);
		add(Box.createHorizontalGlue());

		updateSize();

	}

	public void updateSize() {

		javax.swing.SwingUtilities.invokeLater(() -> {
			System.out.println("Actual: " + fBox.getSize()
					+ " Preferred: " + fBox.getPreferredSize()
					+ " Minimum: " + fBox.getMinimumSize()
					+ " Font: " + fBox.getFont().getSize());

			for (java.awt.Component component : fBox.getComponents()) {
				System.out.println(component.getClass().getSimpleName()
						+ ": " + component.getBounds());
			}
		});


		fBox.setMaximumSize(fBox.getMinimumSize());
		setMaximumSize(new Dimension(getMaximumSize().width, getMinimumSize().height));
	}

	public InducementType getInducementType() {
		return fInducementType;
	}

	public int getSelectedAmount() {
		return fAmountSelected;
	}

	public void reset(int pAvailableGold) {
		fAmountSelected = 0;
		fBox.setSelectedIndex(0);
		availableGoldChanged(pAvailableGold);
	}

	private String formatGold(int pAmount) {
		StringBuilder buf = new StringBuilder(Integer.toString(pAmount)).reverse();
		StringBuilder result = new StringBuilder();
		for (int i = 0; i < buf.length(); i++) {
			result.insert(0, buf.charAt(i));
			if ((i + 1) % 3 == 0 && i + 1 < buf.length()) {
				result.insert(0, ",");
			}
		}
		return result.toString();
	}

	public void availableGoldChanged(int pAvailableGold) {
		fHandleEvents = false;
		List<String> anzahl = new ArrayList<>();
		if ((fMax - fAmountSelected) * fCost > pAvailableGold || fBox.getItemCount() < fMax + 1) {
			if (fBox.isEnabled()) {
				for (int i = 0; i <= fAmountSelected; i++) {
					anzahl.add(Integer.toString(i));
				}
				for (int i = fAmountSelected + 1; i <= fMax && (i - fAmountSelected) * fCost <= pAvailableGold; i++) {
					anzahl.add(Integer.toString(i));
				}
				if (fBox.getItemCount() > anzahl.size()) {
					for (int i = fBox.getItemCount(); i > anzahl.size(); i--) {
						fBox.removeItemAt(i - 1);
					}
				} else {
					for (int i = fBox.getItemCount() + 1; i <= anzahl.size(); i++) {
						fBox.addItem(anzahl.get(i - 1));
					}
				}
			}
		}
		fHandleEvents = true;
	}

	public int getCurrentCost() {
		return fAmountSelected * fCost;

	}

	public int getCost() {
		return fCost;
	}

	public boolean canBuyMore() {
		return fBox.isEnabled() && fAmountSelected < fMax;
	}

	public void actionPerformed(ActionEvent e) {
		if (fHandleEvents) {
			fAmountSelected = Integer.parseInt(fBox.getItemAt(fBox.getSelectedIndex()));
			fActionListener.actionPerformed(e);
		}
	}

	public void setSelectionEnabled(boolean enabled) {
		fBox.setEnabled(enabled);
	}
}
