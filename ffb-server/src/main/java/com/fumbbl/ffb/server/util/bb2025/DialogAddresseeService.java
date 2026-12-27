package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.dialog.DialogApothecaryChoiceParameter;
import com.fumbbl.ffb.dialog.DialogArgueTheCallParameter;
import com.fumbbl.ffb.dialog.DialogBlockRollPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogBriberyAndCorruptionParameter;
import com.fumbbl.ffb.dialog.DialogBribesParameter;
import com.fumbbl.ffb.dialog.DialogBuyPrayersAndInducementsParameter;
import com.fumbbl.ffb.dialog.DialogConfirmEndActionParameter;
import com.fumbbl.ffb.dialog.DialogInjuryModificationChoiceParameter;
import com.fumbbl.ffb.dialog.DialogInvalidSolidDefenceParameter;
import com.fumbbl.ffb.dialog.DialogKickOffResultParameter;
import com.fumbbl.ffb.dialog.DialogKickSkillParameter;
import com.fumbbl.ffb.dialog.DialogOpponentBlockSelectionPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogPileDriverParameter;
import com.fumbbl.ffb.dialog.DialogPlayerChoiceParameter;
import com.fumbbl.ffb.dialog.DialogReRollBlockForTargetsPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogReRollForTargetsPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogReRollModifierChoiceParameter;
import com.fumbbl.ffb.dialog.DialogReRollPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogReRollRegenerationMultipleParameter;
import com.fumbbl.ffb.dialog.DialogReceiveChoiceParameter;
import com.fumbbl.ffb.dialog.DialogSelectKeywordParameter;
import com.fumbbl.ffb.dialog.DialogSelectPositionParameter;
import com.fumbbl.ffb.dialog.DialogSelectSkillParameter;
import com.fumbbl.ffb.dialog.DialogSetupErrorParameter;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.dialog.DialogUseApothecariesParameter;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.dialog.DialogUseChainsawParameter;
import com.fumbbl.ffb.dialog.DialogUseInducementParameter;
import com.fumbbl.ffb.dialog.DialogWizardSpellParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.UtilServerSteps;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Finds out which team is asked by the dialog the game is currently waiting for.
 * <p>
 * Dialogs carry the addressee as team or player. Those that carry neither are unknown to this service, so steps showing
 * them have to check the sender of the answer themselves.
 */
public class DialogAddresseeService {

	private final Map<Class<? extends IDialogParameter>, BiFunction<Game, IDialogParameter, Team>> addressees =
		new HashMap<>();

	public DialogAddresseeService() {
		addTeam(DialogArgueTheCallParameter.class, DialogArgueTheCallParameter::getTeamId);
		addTeam(DialogBriberyAndCorruptionParameter.class, DialogBriberyAndCorruptionParameter::getTeamId);
		addTeam(DialogBribesParameter.class, DialogBribesParameter::getTeamId);
		addTeam(DialogBuyPrayersAndInducementsParameter.class, DialogBuyPrayersAndInducementsParameter::getTeamId);
		addTeam(DialogConfirmEndActionParameter.class, DialogConfirmEndActionParameter::getTeamId);
		addTeam(DialogInjuryModificationChoiceParameter.class, DialogInjuryModificationChoiceParameter::getTeamId);
		addTeam(DialogInvalidSolidDefenceParameter.class, DialogInvalidSolidDefenceParameter::getTeamId);
		addTeam(DialogKickOffResultParameter.class, DialogKickOffResultParameter::getTeamId);
		addTeam(DialogOpponentBlockSelectionPropertiesParameter.class, DialogOpponentBlockSelectionPropertiesParameter::getTeamId);
		addTeam(DialogPileDriverParameter.class, DialogPileDriverParameter::getTeamId);
		addTeam(DialogPlayerChoiceParameter.class, DialogPlayerChoiceParameter::getTeamId);
		addTeam(DialogSelectPositionParameter.class, DialogSelectPositionParameter::getTeamId);
		addTeam(DialogSetupErrorParameter.class, DialogSetupErrorParameter::getTeamId);
		addTeam(DialogUseApothecariesParameter.class, DialogUseApothecariesParameter::getTeamId);
		addTeam(DialogUseChainsawParameter.class, DialogUseChainsawParameter::getTeamId);
		addTeam(DialogUseInducementParameter.class, DialogUseInducementParameter::getTeamId);
		addTeam(DialogWizardSpellParameter.class, DialogWizardSpellParameter::getTeamId);
		addTeam(DialogBlockRollPropertiesParameter.class, DialogBlockRollPropertiesParameter::getChoosingTeamId);
		addTeam(DialogReceiveChoiceParameter.class, DialogReceiveChoiceParameter::getChoosingTeamId);
		addPlayer(DialogApothecaryChoiceParameter.class, DialogApothecaryChoiceParameter::getPlayerId);
		addPlayer(DialogKickSkillParameter.class, DialogKickSkillParameter::getPlayerId);
		addPlayer(DialogReRollBlockForTargetsPropertiesParameter.class,
			DialogReRollBlockForTargetsPropertiesParameter::getPlayerId);
		addPlayer(DialogReRollForTargetsPropertiesParameter.class, DialogReRollForTargetsPropertiesParameter::getPlayerId);
		addPlayer(DialogReRollModifierChoiceParameter.class, DialogReRollModifierChoiceParameter::getPlayerId);
		addPlayer(DialogReRollPropertiesParameter.class, DialogReRollPropertiesParameter::getPlayerId);
		addPlayer(DialogSelectKeywordParameter.class, DialogSelectKeywordParameter::getPlayerId);
		addPlayer(DialogSelectSkillParameter.class, DialogSelectSkillParameter::getPlayerId);
		addPlayer(DialogSkillUseParameter.class, DialogSkillUseParameter::getPlayerId);
		addPlayer(DialogUseApothecaryParameter.class, DialogUseApothecaryParameter::getPlayerId);
		addPlayer(DialogReRollRegenerationMultipleParameter.class, parameter -> firstOrNull(parameter.getPlayerIds()));
	}

	/**
	 * @return the team that has to answer the current dialog, null if there is no dialog or its addressee is unknown
	 */
	public Team findAddressee(Game game) {
		IDialogParameter dialogParameter = game.getDialogParameter();
		if (dialogParameter == null || !addressees.containsKey(dialogParameter.getClass())) {
			return null;
		}
		return addressees.get(dialogParameter.getClass()).apply(game, dialogParameter);
	}

	/**
	 * @return true if the command is sent by the coach who has to answer the current dialog, false for any other sender
	 * and if there is no known addressee
	 */
	public boolean isFromAddressee(GameState gameState, ReceivedCommand receivedCommand) {
		Game game = gameState.getGame();
		Team addressee = findAddressee(game);
		if (addressee == null) {
			return false;
		}
		return addressee == game.getTeamHome()
			? UtilServerSteps.checkCommandIsFromHomePlayer(gameState, receivedCommand)
			: UtilServerSteps.checkCommandIsFromAwayPlayer(gameState, receivedCommand);
	}

	private <T extends IDialogParameter> void addTeam(Class<T> dialogClass, Function<T, String> teamId) {
		addressees.put(dialogClass, (game, parameter) -> game.getTeamById(teamId.apply(dialogClass.cast(parameter))));
	}

	private <T extends IDialogParameter> void addPlayer(Class<T> dialogClass, Function<T, String> playerId) {
		addressees.put(dialogClass,
			(game, parameter) -> game.findTeam(game.getPlayerById(playerId.apply(dialogClass.cast(parameter)))));
	}

	private String firstOrNull(List<String> ids) {
		return ids.isEmpty() ? null : ids.get(0);
	}
}
