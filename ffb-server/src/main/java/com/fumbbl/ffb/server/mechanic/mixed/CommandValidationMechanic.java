package com.fumbbl.ffb.server.mechanic.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;

import org.eclipse.jetty.websocket.api.Session;

/**
 * Accepts every command, only the 2025 rules validate them.
 */
@RulesCollection(RulesCollection.Rules.BB2016)
@RulesCollection(RulesCollection.Rules.BB2020)
public class CommandValidationMechanic extends com.fumbbl.ffb.server.mechanic.CommandValidationMechanic {

	@Override
	public boolean acceptsReRollAnswer(IStep step, ReceivedCommand receivedCommand) {
		return true;
	}

	@Override
	public boolean acceptsSingleUseReRollPlayer(IStep step, ReceivedCommand receivedCommand) {
		return true;
	}

	@Override
	public boolean acceptsSkillAnswer(IStep step, ClientCommandUseSkill useSkillCommand, Session sender) {
		return true;
	}

	@Override
	public boolean acceptsConcessionAnswer(IStep step, ReceivedCommand receivedCommand) {
		return true;
	}
}
