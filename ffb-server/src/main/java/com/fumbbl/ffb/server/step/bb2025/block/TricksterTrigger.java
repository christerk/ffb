package com.fumbbl.ffb.server.step.bb2025.block;

/**
 * What the Trickster player is targeted by, determines when {@link StepTrickster} offers Trickster.
 */
public enum TricksterTrigger {
	/**
	 * A Block action or a Special action replacing a Block action, the block sequence handles the ball afterwards.
	 */
	BLOCK,
	/**
	 * A Hypnotic Gaze, Trickster is only offered if the gaze is actually attempted.
	 */
	HYPNOTIC_GAZE,
	/**
	 * A star player special rule like Black Ink, "Excuse Me, Are You a Zoat?" or Look Into My Eyes.
	 */
	STAR_PLAYER_RULE
}
