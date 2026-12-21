package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.bb2025.block.TricksterTrigger;
import com.fumbbl.ffb.server.step.generator.Sequence;
import com.fumbbl.ffb.server.util.UtilServerDialog;

import static com.fumbbl.ffb.server.step.StepParameter.from;

/**
 * Lets a player targeted by a star player special rule use Trickster before the rule is resolved.
 */
public class TricksterService {

	/**
	 * If the target has Trickster, pushes the current step back on the stack with a Trickster step on top of it, so the
	 * current step is started again once Trickster has been resolved. The calling step has to proceed with
	 * StepAction.NEXT_STEP and must not call this again when it is started again.
	 *
	 * @return true if the Trickster step was pushed
	 */
	public boolean pushTricksterForStarPlayerRule(GameState gameState, Player<?> target) {
		if (target == null || !target.hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)) {
			return false;
		}
		UtilServerDialog.hideDialog(gameState);
		gameState.pushCurrentStepOnStack();
		Sequence sequence = new Sequence(gameState);
		sequence.add(StepId.TRICKSTER, from(StepParameterKey.TRICKSTER_TRIGGER, TricksterTrigger.STAR_PLAYER_RULE),
			from(StepParameterKey.TARGET_PLAYER_ID, target.getId()));
		gameState.getStepStack().push(sequence.getSequence());
		return true;
	}
}
