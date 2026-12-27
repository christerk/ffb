package com.fumbbl.ffb.server.mechanic.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.dialog.DialogConcedeGameParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.util.OfferedSkillService;
import com.fumbbl.ffb.server.util.RejectedCommandLogger;
import com.fumbbl.ffb.server.util.bb2025.DialogAddresseeService;

import org.eclipse.jetty.websocket.api.Session;

@RulesCollection(RulesCollection.Rules.BB2025)
public class CommandValidationMechanic extends com.fumbbl.ffb.server.mechanic.CommandValidationMechanic {

	private final DialogAddresseeService dialogAddresseeService = new DialogAddresseeService();
	private final OfferedSkillService offeredSkillService = new OfferedSkillService();
	private final RejectedCommandLogger rejectedCommandLogger = new RejectedCommandLogger();

	@Override
	public boolean acceptsReRollAnswer(IStep step, ReceivedCommand receivedCommand) {
		return accept(step, receivedCommand, isFromAddressee(step, receivedCommand),
			"no re-roll dialog for this coach");
	}

	/**
	 * There are no single use team re-rolls provided by players in these rules, so this choice is never asked for.
	 */
	@Override
	public boolean acceptsSingleUseReRollPlayer(IStep step, ReceivedCommand receivedCommand) {
		return accept(step, receivedCommand, false, "choice is never offered");
	}

	@Override
	public boolean acceptsSkillAnswer(IStep step, ClientCommandUseSkill useSkillCommand, Session sender) {
		ReceivedCommand receivedCommand = new ReceivedCommand(useSkillCommand, sender);
		String playerId = offeredSkillService.offeringPlayerId(step.getGameState().getGame(), useSkillCommand.getSkill());
		boolean offered = playerId != null && playerId.equals(useSkillCommand.getPlayerId())
			&& isFromAddressee(step, receivedCommand);
		return accept(step, receivedCommand, offered, "skill is not offered to this coach for the player");
	}

	/**
	 * Only the active coach can request a concession, so only they can answer the dialog.
	 */
	@Override
	public boolean acceptsConcessionAnswer(IStep step, ReceivedCommand receivedCommand) {
		GameState gameState = step.getGameState();
		Game game = gameState.getGame();
		boolean requested = game.getDialogParameter() instanceof DialogConcedeGameParameter
			&& UtilServerSteps.checkCommandIsFromCurrentPlayer(gameState, receivedCommand);
		return accept(step, receivedCommand, requested, "this coach did not request a concession");
	}

	private boolean isFromAddressee(IStep step, ReceivedCommand receivedCommand) {
		return dialogAddresseeService.isFromAddressee(step.getGameState(), receivedCommand);
	}

	private boolean accept(IStep step, ReceivedCommand receivedCommand, boolean acceptable, String reason) {
		if (!acceptable) {
			rejectedCommandLogger.log(step, receivedCommand, reason);
		}
		return acceptable;
	}
}
