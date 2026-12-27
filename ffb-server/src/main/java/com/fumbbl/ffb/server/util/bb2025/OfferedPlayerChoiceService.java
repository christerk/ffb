package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.PlayerChoiceMode;
import com.fumbbl.ffb.dialog.DialogPlayerChoiceParameter;
import com.fumbbl.ffb.net.commands.ClientCommandPlayerChoice;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Tells if a player choice sent by a client answers the player choice dialog the game is currently waiting for.
 */
public class OfferedPlayerChoiceService {

	private final DialogAddresseeService dialogAddresseeService = new DialogAddresseeService();

	/**
	 * @return the ids of the selected players, which is an empty list if the coach selected none and the dialog allows
	 * that. Empty if the choice is not acceptable, because the current dialog does not ask the sender for this choice or
	 * it does not offer this selection.
	 */
	public Optional<List<String>> findSelection(GameState gameState, ReceivedCommand receivedCommand,
		PlayerChoiceMode expectedMode) {
		ClientCommandPlayerChoice command = (ClientCommandPlayerChoice) receivedCommand.getCommand();
		if (!(gameState.getGame().getDialogParameter() instanceof DialogPlayerChoiceParameter)) {
			return Optional.empty();
		}
		DialogPlayerChoiceParameter dialog = (DialogPlayerChoiceParameter) gameState.getGame().getDialogParameter();
		if (dialog.getPlayerChoiceMode() != expectedMode || command.getPlayerChoiceMode() != expectedMode
			|| !dialogAddresseeService.isFromAddressee(gameState, receivedCommand)) {
			return Optional.empty();
		}
		List<String> selection = Arrays.asList(command.getPlayerIds());
		boolean distinct = new HashSet<>(selection).size() == selection.size();
		boolean offered = Arrays.asList(dialog.getPlayerIds()).containsAll(selection);
		boolean allowedNumber = selection.size() >= dialog.getMinSelects() && selection.size() <= dialog.getMaxSelects();
		return distinct && offered && allowedNumber ? Optional.of(selection) : Optional.empty();
	}
}
