package com.fumbbl.ffb.server.mechanic;

import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;

import org.eclipse.jetty.websocket.api.Session;

/**
 * Tells the step base classes, which are shared by all rulesets, if a client command is an acceptable answer to what the
 * game is currently waiting for. Commands that are not acceptable have to be ignored.
 */
public abstract class CommandValidationMechanic implements Mechanic {

	@Override
	public Type getType() {
		return Type.COMMAND_VALIDATION;
	}

	/**
	 * @return whether the sender may decide about the re-roll the current dialog asks for
	 */
	public abstract boolean acceptsReRollAnswer(IStep step, ReceivedCommand receivedCommand);

	/**
	 * @return whether the choice of the player providing a single use team re-roll is acceptable
	 */
	public abstract boolean acceptsSingleUseReRollPlayer(IStep step, ReceivedCommand receivedCommand);

	/**
	 * @return whether the skill use command answers the current dialog
	 */
	public abstract boolean acceptsSkillAnswer(IStep step, ClientCommandUseSkill useSkillCommand, Session sender);

	/**
	 * @return whether the sender may confirm or deny a concession
	 */
	public abstract boolean acceptsConcessionAnswer(IStep step, ReceivedCommand receivedCommand);
}
