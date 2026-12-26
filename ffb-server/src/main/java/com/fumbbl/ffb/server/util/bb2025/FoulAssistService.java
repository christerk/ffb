package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.CommonPropertyValue;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.util.UtilPlayer;

/**
 * BB2025: Determines the assists modifying the armour roll of a foul, respecting the fouling coach's
 * SETTING_OFFENSIVE_FOUL_ASSISTS value.
 */
public class FoulAssistService {

	/**
	 * Only an explicit "no" ignores offensive assists, a missing or unknown setting keeps them applied. Defensive
	 * assists always count.
	 *
	 * @return offensive assists minus defensive assists
	 */
	public int findFoulAssists(GameState gameState, Player<?> attacker, Player<?> defender) {
		Game game = gameState.getGame();
		String setting = gameState.getGameplaySetting(game.getTeamHome().hasPlayer(attacker),
			CommonProperty.SETTING_OFFENSIVE_FOUL_ASSISTS);
		if (CommonPropertyValue.SETTING_OFFENSIVE_FOUL_ASSISTS_NO.equals(setting)) {
			return -UtilPlayer.findDefensiveFoulAssists(game, attacker, defender);
		}
		return UtilPlayer.findFoulAssists(game, attacker, defender);
	}
}
