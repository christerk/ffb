package com.fumbbl.ffb.dialog;

import com.fumbbl.ffb.IDialogParameter;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ScanResult;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The server only accepts answers from the coach asked by a dialog. A new dialog therefore has to implement
 * {@link TeamDialogParameter}, {@link PlayerDialogParameter} or {@link AddressedDialogParameter}. Only if it does not
 * know who is asked, add it to {@link #WITHOUT_ADDRESSEE} and check the sender in the step showing it.
 */
class AddressedDialogParameterTest {

	private static final List<Class<?>> WITHOUT_ADDRESSEE = Arrays.asList(
		DialogBloodlustActionParameter.class,
		DialogCoinChoiceParameter.class,
		DialogConcedeGameParameter.class,
		DialogDefenderActionParameter.class,
		DialogFollowupChoiceParameter.class,
		DialogGameStatisticsParameter.class,
		DialogInformationOkayParameter.class,
		DialogInterceptionParameter.class,
		DialogJoinParameter.class,
		DialogKickoffReturnParameter.class,
		DialogPassBlockParameter.class,
		DialogPenaltyShootoutParameter.class,
		DialogPickUpChoiceParameter.class,
		DialogPuntToCrowdParameter.class,
		DialogSelectBlitzTargetParameter.class,
		DialogSelectWeatherParameter.class,
		DialogStartGameParameter.class,
		DialogSwarmingErrorParameter.class,
		DialogSwarmingPlayersParameter.class,
		DialogTeamSetupParameter.class,
		DialogTouchbackParameter.class
	);

	/**
	 * Only shown by older rules, which do not check the sender, or not shown at all.
	 */
	private static final List<Class<?>> NOT_USED_BY_CURRENT_RULES = Arrays.asList(
		DialogBlockRollParameter.class,
		DialogBlockRollPartialReRollParameter.class,
		DialogBuyCardsParameter.class,
		DialogBuyCardsAndInducementsParameter.class,
		DialogBuyInducementsParameter.class,
		DialogJourneymenParameter.class,
		DialogOpponentBlockSelectionParameter.class,
		DialogPettyCashParameter.class,
		DialogPilingOnParameter.class,
		DialogReRollParameter.class,
		DialogReRollBlockForTargetsParameter.class,
		DialogReRollForTargetsParameter.class,
		DialogSelectGazeTargetParameter.class,
		DialogUseIgorParameter.class,
		DialogUseIgorsParameter.class,
		DialogUseMortuaryAssistantParameter.class,
		DialogUseMortuaryAssistantsParameter.class,
		DialogWinningsReRollParameter.class
	);

	@Test
	void everyDialogKnowsItsAddresseeOrIsAKnownException() {
		List<String> expected = Stream.concat(WITHOUT_ADDRESSEE.stream(), NOT_USED_BY_CURRENT_RULES.stream())
			.map(Class::getSimpleName).sorted().collect(Collectors.toList());

		List<Class<?>> dialogs = findDialogs();
		assertFalse(dialogs.isEmpty());
		List<String> withoutAddressee = dialogs.stream()
			.filter(dialog -> !AddressedDialogParameter.class.isAssignableFrom(dialog))
			.map(Class::getSimpleName).sorted().collect(Collectors.toList());

		assertEquals(expected, withoutAddressee);
	}

	private List<Class<?>> findDialogs() {
		try (ScanResult scanResult = new ClassGraph().enableClassInfo().acceptPackages("com.fumbbl.ffb").scan()) {
			return scanResult.getClassesImplementing(IDialogParameter.class.getName()).loadClasses().stream()
				.filter(dialog -> !Modifier.isAbstract(dialog.getModifiers())).collect(Collectors.toList());
		}
	}
}
