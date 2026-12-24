package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.injury.injuryType.ModificationAwareInjuryTypeServer;

/**
 * BB2025: starts an injury with modification chains. All outcomes reachable by modifying skills are precomputed, the
 * injury starts at the unmodified root and its final result is only known once the drop player step resolved the tree.
 */
public class InjuryChainService {

	public InjuryResult startInjury(GameState gameState, ModificationAwareInjuryTypeServer<?> injuryType,
		Player<?> attacker, Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate) {
		InjuryTree tree = new InjuryTreeBuilder().build(gameState, injuryType, injuryType.injuryContext(),
			defenderCoordinate, fromCoordinate, attackerRoleId(injuryType, attacker, defender),
			injuryType.stunIsTreatedAsKo());
		InjuryResult injuryResult = new InjuryResult();
		injuryResult.setTree(tree);
		injuryResult.setInjuryContext(tree.getRoot().getContext());
		return injuryResult;
	}

	/**
	 * The player asked on the attacker side: the attacker, or the defender for self inflicted chainsaw and vomit
	 * injuries.
	 */
	private String attackerRoleId(ModificationAwareInjuryTypeServer<?> injuryType, Player<?> attacker,
		Player<?> defender) {
		if (attacker != null) {
			return attacker.getId();
		}
		if (injuryType.injuryType().isChainsaw() || injuryType.injuryType().isVomitLike()) {
			return defender.getId();
		}
		return null;
	}
}
