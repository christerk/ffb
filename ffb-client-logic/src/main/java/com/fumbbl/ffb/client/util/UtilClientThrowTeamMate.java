package com.fumbbl.ffb.client.util;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.layer.FieldLayerOverPlayers;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;

/**
 *
 * @author Kalimar
 */
public class UtilClientThrowTeamMate {

	public static void updateThrownPlayer(FantasyFootballClient pClient) {
		if (pClient != null) {
			Game game = pClient.getGame();
			FieldModel fieldModel = game.getFieldModel();
			FieldLayerOverPlayers layer = pClient.getUserInterface().getFieldComponent().getLayerOverPlayers();
			Player<?> thrownPlayer = game.getDefender();
			FieldCoordinate scatterCoordinate = findScatterCoordinate(game.getDialogParameter());
			if ((thrownPlayer != null) && (scatterCoordinate != null)) {
				layer.drawScatteredPlayer(game, thrownPlayer, scatterCoordinate, hasBall(fieldModel, thrownPlayer));
			} else if ((thrownPlayer != null)
					&& (fieldModel.getPlayerState(thrownPlayer).getBase() == PlayerState.PICKED_UP)) {
				FieldCoordinate throwerCoordinate = fieldModel.getPlayerCoordinate(game.getActingPlayer().getPlayer());
				layer.drawThrownPlayer(game, thrownPlayer, throwerCoordinate, hasBall(fieldModel, thrownPlayer));
			} else {
				layer.removeThrownPlayer();
			}
		}
	}

	private static boolean hasBall(FieldModel fieldModel, Player<?> thrownPlayer) {
		FieldCoordinate coordinate = fieldModel.getPlayerCoordinate(thrownPlayer);
		return (coordinate != null) && coordinate.equals(fieldModel.getBallCoordinate());
	}

	private static FieldCoordinate findScatterCoordinate(IDialogParameter dialogParameter) {
		return (dialogParameter instanceof DialogSkillUseParameter)
			? ((DialogSkillUseParameter) dialogParameter).getThrownPlayerCoordinate() : null;
	}

}
