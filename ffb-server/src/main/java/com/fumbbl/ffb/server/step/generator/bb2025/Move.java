package com.fumbbl.ffb.server.step.generator.bb2025;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.IStepLabel;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.bb2025.block.TricksterTrigger;
import com.fumbbl.ffb.server.step.generator.Sequence;

import static com.fumbbl.ffb.server.step.StepParameter.from;

@RulesCollection(RulesCollection.Rules.BB2025)
public class Move extends com.fumbbl.ffb.server.step.generator.Move {

	@Override
	public void pushSequence(SequenceParams params) {
		GameState gameState = params.getGameState();

		Sequence sequence = new Sequence(gameState);

		sequence.add(StepId.INIT_MOVING, from(StepParameterKey.GOTO_LABEL_ON_END, IStepLabel.END_MOVING),
			from(StepParameterKey.MOVE_STACK, params.getMoveStack()),
			from(StepParameterKey.GAZE_VICTIM_ID, params.getGazeVictimId()),
			from(StepParameterKey.BALL_AND_CHAIN_RE_ROLL_SETTING, params.getBallAndChainRrSetting()));

		ActivationSequenceBuilder.create().withFailureLabel(IStepLabel.END_MOVING).withEventualDefender(params.getGazeVictimId())
			.preventNullDefender().addTo(sequence);

		sequence.add(StepId.FOUL_APPEARANCE, from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.END_MOVING));
		sequence.add(StepId.DUMP_OFF);
		sequence.add(StepId.TRICKSTER, from(StepParameterKey.TRICKSTER_TRIGGER, TricksterTrigger.HYPNOTIC_GAZE));
		sequence.add(StepId.HYPNOTIC_GAZE, IStepLabel.HYPNOTIC_GAZE,
			from(StepParameterKey.GOTO_LABEL_ON_END, IStepLabel.END_MOVING));
		sequence.add(StepId.MOVE_BALL_AND_CHAIN, from(StepParameterKey.GOTO_LABEL_ON_END, IStepLabel.END_MOVING),
			from(StepParameterKey.GOTO_LABEL_ON_FALL_DOWN, IStepLabel.FALL_DOWN));

		sequence.add(StepId.MOVE);
		// Do GFI twice to deal with Ball and Chain separately.
		sequence.add(StepId.GO_FOR_IT, from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.STEADY_FOOTING));
		sequence.add(StepId.GO_FOR_IT, from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.STEADY_FOOTING),
			from(StepParameterKey.BALL_AND_CHAIN_GFI, true));
		sequence.add(StepId.STEADY_FOOTING, IStepLabel.STEADY_FOOTING,
			from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.FALL_DOWN));

		sequence.add(StepId.TENTACLES, from(StepParameterKey.GOTO_LABEL_ON_SUCCESS, IStepLabel.END_MOVING));
		sequence.add(StepId.JUMP, from(StepParameterKey.MOVE_START, params.getMoveStart()),
			from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.STEADY_FOOTING));
		sequence.add(StepId.STEADY_FOOTING, IStepLabel.STEADY_FOOTING,
			from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.FALL_DOWN));

		sequence.add(StepId.MOVE_DODGE, from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.STEADY_FOOTING));
		sequence.add(StepId.DIVING_TACKLE, from(StepParameterKey.GOTO_LABEL_ON_SUCCESS, IStepLabel.RETRY_DODGE));
		sequence.jump(IStepLabel.SHADOWING);
		sequence.add(StepId.MOVE_DODGE, IStepLabel.RETRY_DODGE,
			from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.STEADY_FOOTING));
		sequence.add(StepId.STEADY_FOOTING, IStepLabel.STEADY_FOOTING,
			from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.FALL_DOWN));

		sequence.add(StepId.DROP_DIVING_TACKLER);
		sequence.add(StepId.SHADOWING, IStepLabel.SHADOWING);
		sequence.add(StepId.PICK_UP, from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.SCATTER_BALL));
		sequence.jump(IStepLabel.SCATTER_BALL);
		sequence.add(StepId.DROP_DIVING_TACKLER, IStepLabel.FALL_DOWN);
		sequence.add(StepId.SHADOWING);
		sequence.add(StepId.FALL_DOWN);
		sequence.add(StepId.HANDLE_DROP_PLAYER_CONTEXT);
		sequence.add(StepId.PLACE_BALL);

		sequence.add(StepId.APOTHECARY, from(StepParameterKey.APOTHECARY_MODE, ApothecaryMode.DEFENDER));
		sequence.add(StepId.APOTHECARY, from(StepParameterKey.APOTHECARY_MODE, ApothecaryMode.ATTACKER));

		sequence.add(StepId.TRAP_DOOR, IStepLabel.SCATTER_BALL);
		sequence.add(StepId.APOTHECARY, from(StepParameterKey.APOTHECARY_MODE, ApothecaryMode.TRAP_DOOR));
		sequence.add(StepId.CATCH_SCATTER_THROW_IN);

		sequence.add(StepId.END_MOVING, IStepLabel.END_MOVING, from(StepParameterKey.BLOOD_LUST_ACTION, params.getBloodlustAction()));
		// may insert endTurn or block sequence add this point

		gameState.getStepStack().push(sequence.getSequence());
	}
}
