package com.fumbbl.ffb.client.dialog;

import javax.swing.Icon;

import com.fumbbl.ffb.client.ui.swing.Scalable;
import com.fumbbl.ffb.client.ui.swing.ScalableIcon;
import com.fumbbl.ffb.model.Player;

/**
 *
 * @author Kalimar
 */
public final class PlayerCheckListItem implements Scalable {

	private Player<?> fPlayer;
	private ScalableIcon fIcon;
	private String fText;
	private boolean fSelected = false;

	public PlayerCheckListItem(Player<?> pPlayer, ScalableIcon pIcon, String pText) {
		fPlayer = pPlayer;
		fIcon = pIcon;
		fText = pText;
		setSelected(false);
	}

	public boolean isSelected() {
		return fSelected;
	}

	public void setSelected(boolean pSelected) {
		fSelected = pSelected;
	}

	public Player<?> getPlayer() {
		return fPlayer;
	}

	public Icon getIcon() {
		return fIcon;
	}

	public String getText() {
		return fText;
	}

	@Override
	public void updateScale() {
		fIcon = fIcon.rescale();
	}

}
