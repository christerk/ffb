package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.ApothecaryStatus;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.InducementSet;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.net.commands.ClientCommandUseInducement;
import com.fumbbl.ffb.report.ReportInducement;
import com.fumbbl.ffb.report.bb2025.ReportBretonnianPastriesRoll;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerInducementUse;
import com.fumbbl.ffb.util.ArrayTool;

import java.util.Collections;
import java.util.Optional;

/**
 * Offers and resolves inducements with {@link Usage#KNOCKOUT_RESERVE} (Bretonnian Pastries): once a player is
 * Knocked Out, the coach of the player's team may use the inducement to move the player to the Reserves box on a
 * successful roll. The inducement is offered in the apothecary dialog, together with the apothecaries if the coach
 * is asked about them, or on its own if not.
 */
public class KnockoutReserveService {

	/**
	 * @return the knockout reserve inducement of the given set that still has uses left
	 */
	public Optional<InducementType> availableInducement(InducementSet inducementSet) {
		return Optional.ofNullable(inducementSet.forUsage(Usage.KNOCKOUT_RESERVE)).filter(inducementSet::hasUsesLeft);
	}

	/**
	 * @return true if the injury is a knock out
	 */
	public boolean isEligible(InjuryResult injuryResult) {
		return injuryResult.injuryContext().isKnockedOut();
	}

	/**
	 * @return the inducement to offer for the injury, empty if it is no knock out or no inducement has uses left
	 */
	public Optional<InducementType> inducementFor(InjuryResult injuryResult, InducementSet inducementSet) {
		return isEligible(injuryResult) ? availableInducement(inducementSet) : Optional.empty();
	}

	/**
	 * Shows the apothecary dialog with the inducement as the only option to the coach of the injured player, for an
	 * injury the coach is not asked about apothecaries for, and waits for the answer.
	 */
	public void offerWithoutApothecary(IStep step, InjuryResult injuryResult, InducementType inducementType) {
		InjuryContext injuryContext = injuryResult.injuryContext();
		UtilServerDialog.showDialog(step.getGameState(), new DialogUseApothecaryParameter(injuryContext.getDefenderId(),
			injuryContext.getPlayerState(), injuryContext.getSeriousInjury(), Collections.emptyList(), inducementType), true);
		injuryContext.setApothecaryStatus(ApothecaryStatus.WAIT_FOR_PASTRIES_USE);
		step.getResult().setNextAction(StepAction.CONTINUE);
	}

	/**
	 * @param receivedCommand a CLIENT_USE_INDUCEMENT command
	 * @return true if the command uses a knockout reserve inducement for the injured player and comes from the coach
	 * of the player's team
	 */
	public boolean isAnswer(GameState gameState, ReceivedCommand receivedCommand, Player<?> injuredPlayer) {
		ClientCommandUseInducement command = (ClientCommandUseInducement) receivedCommand.getCommand();
		InducementType inducementType = command.getInducementType();
		String[] playerIds = command.getPlayerIds();
		return ArrayTool.isProvided(playerIds) && injuredPlayer.getId().equals(playerIds[0])
			&& (inducementType != null) && inducementType.hasUsage(Usage.KNOCKOUT_RESERVE)
			&& UtilServerSteps.checkCommandIsFromPlayerTeam(gameState, receivedCommand, injuredPlayer);
	}

	/**
	 * Records that the coach declined the inducement offered on its own.
	 */
	public void decline(InjuryResult injuryResult) {
		injuryResult.injuryContext().setApothecaryStatus(ApothecaryStatus.DO_NOT_USE_PASTRIES);
	}

	/**
	 * Puts an injury waiting in the apothecary dialog back to its status before the dialog, so the step offers the
	 * apothecary and the pastries for it again: {@link ApothecaryStatus#DO_REQUEST} if the apothecary was offered,
	 * {@link ApothecaryStatus#NO_APOTHECARY} if the pastries were offered on their own. Other statuses are kept.
	 */
	public void resetOffer(InjuryResult injuryResult) {
		InjuryContext injuryContext = injuryResult.injuryContext();
		ApothecaryStatus status = injuryContext.getApothecaryStatus();
		if (status == ApothecaryStatus.WAIT_FOR_APOTHECARY_USE) {
			injuryContext.setApothecaryStatus(ApothecaryStatus.DO_REQUEST);
		} else if (status == ApothecaryStatus.WAIT_FOR_PASTRIES_USE) {
			injuryContext.setApothecaryStatus(ApothecaryStatus.NO_APOTHECARY);
		}
	}

	/**
	 * Uses the inducement for the injury: it is consumed and rolled for. On a successful roll the injury is changed to
	 * {@link PlayerState#RESERVE}. On a failed roll the offer is reset (see {@link #resetOffer(InjuryResult)}), so the
	 * coach is asked again and can use further pastries or the apothecary offered alongside them.
	 *
	 * @param inducementType the inducement sent by the client
	 * @return true if the roll was successful and the player goes to the Reserves box
	 */
	public boolean use(IStep step, InjuryResult injuryResult, Player<?> injuredPlayer, InducementType inducementType,
										 InducementSet inducementSet) {
		InjuryContext injuryContext = injuryResult.injuryContext();
		resetOffer(injuryResult);
		if ((inducementType == null) || !inducementType.hasUsage(Usage.KNOCKOUT_RESERVE)
			|| !UtilServerInducementUse.useInducement(inducementType, 1, inducementSet)) {
			return false;
		}
		String teamId = injuredPlayer.getTeam().getId();
		step.getResult().addReport(new ReportInducement(teamId, inducementType, 1));
		int roll = step.getGameState().getDiceRoller().rollDice(6);
		boolean successful = roll >= ReportBretonnianPastriesRoll.MINIMUM_ROLL;
		step.getResult().addReport(new ReportBretonnianPastriesRoll(teamId, injuredPlayer.getId(), roll, successful));
		if (successful) {
			injuryContext.setInjury(new PlayerState(PlayerState.RESERVE));
			injuryContext.setApothecaryStatus(ApothecaryStatus.USE_PASTRIES);
		}
		return successful;
	}
}
