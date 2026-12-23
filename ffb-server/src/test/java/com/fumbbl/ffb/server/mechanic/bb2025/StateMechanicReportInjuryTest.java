package com.fumbbl.ffb.server.mechanic.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.factory.ReportFactory;
import com.fumbbl.ffb.injury.context.InjuryModification;
import com.fumbbl.ffb.injury.context.ModifiedInjuryContext;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.report.ReportId;
import com.fumbbl.ffb.report.ReportInjury;
import com.fumbbl.ffb.report.logcontrol.SkipInjuryParts;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StateMechanicReportInjuryTest {

	private IStep step;
	private ReportInjury reportInjury;

	@BeforeEach
	void setUp() {
		step = mock(IStep.class);
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		ReportFactory reportFactory = mock(ReportFactory.class);
		reportInjury = mock(ReportInjury.class);

		when(step.getGameState()).thenReturn(gameState);
		when(step.getResult()).thenReturn(mock(StepResult.class));
		when(gameState.getGame()).thenReturn(game);
		doReturn(new StateMechanic()).when(game).getMechanic(Mechanic.Type.STATE);
		doReturn(reportFactory).when(game).getFactory(FactoryType.Factory.REPORT);
		when(reportFactory.forId(ReportId.INJURY)).thenReturn(reportInjury);
		when(reportInjury.init(any(), any())).thenReturn(reportInjury);
	}

	@Test
	void declinedArmourModificationDoesNotReportArmourAgainAfterRegeneration() {
		InjuryResult injuryResult = injuryResultWithDeclinedModification(InjuryModification.ARMOUR);

		reportLikeDropPlayerContextAndApothecary(injuryResult);

		assertEquals(Arrays.asList(SkipInjuryParts.INJURY, SkipInjuryParts.ARMOUR_AND_CAS,
			SkipInjuryParts.EVERYTHING_BUT_CAS), reportedSkips(3));
	}

	@Test
	void declinedInjuryModificationDoesNotReportArmourAndInjuryAgainAfterRegeneration() {
		InjuryResult injuryResult = injuryResultWithDeclinedModification(InjuryModification.INJURY);

		reportLikeDropPlayerContextAndApothecary(injuryResult);

		assertEquals(Arrays.asList(SkipInjuryParts.CAS, SkipInjuryParts.ARMOUR_AND_INJURY,
			SkipInjuryParts.EVERYTHING_BUT_CAS), reportedSkips(3));
	}

	@Test
	void declinedArmourModificationIsReportedOnceAfterRegenerationForMultipleApothecary() {
		InjuryResult injuryResult = injuryResultWithDeclinedModification(InjuryModification.ARMOUR);

		reportLikeDropPlayerContextAndApothecaryMultiple(injuryResult);

		assertEquals(Arrays.asList(SkipInjuryParts.INJURY, SkipInjuryParts.ARMOUR_AND_CAS,
			SkipInjuryParts.EVERYTHING_BUT_CAS), reportedSkips(3));
	}

	@Test
	void unmodifiedInjuryReportsOnlyCasAfterRegeneration() {
		InjuryResult injuryResult = new InjuryResult();

		injuryResult.report(step);
		injuryResult.setAlreadyReported(false);
		injuryResult.passedRegeneration();
		injuryResult.report(step);

		assertEquals(Arrays.asList(SkipInjuryParts.CAS, SkipInjuryParts.EVERYTHING_BUT_CAS), reportedSkips(2));
	}

	private InjuryResult injuryResultWithDeclinedModification(InjuryModification modification) {
		InjuryResult injuryResult = new InjuryResult();
		ModifiedInjuryContext modifiedInjuryContext = new ModifiedInjuryContext();
		modifiedInjuryContext.setModification(modification);
		injuryResult.injuryContext().setModifiedInjuryContext(modifiedInjuryContext);
		return injuryResult;
	}

	/**
	 * Mirrors the report calls of StepHandleDropPlayerContext (before the skill use dialog) followed by
	 * StepApothecary (pre regeneration report, then the report after regeneration for a player not needing an apothecary)
	 * when the coach declined the skill use, so the modified context stays attached to the original one.
	 */
	private void reportLikeDropPlayerContextAndApothecary(InjuryResult injuryResult) {
		injuryResult.report(step);

		injuryResult.report(step);
		injuryResult.setAlreadyReported(false);
		injuryResult.passedRegeneration();
		injuryResult.report(step);
	}

	/**
	 * Mirrors the report calls of StepHandleDropPlayerContext (before the skill use dialog) followed by
	 * StepApothecaryMultiple (pre regeneration report in regenerationHandled, the cas report after regeneration
	 * and the report before requesting an apothecary) when the coach declined the skill use.
	 */
	private void reportLikeDropPlayerContextAndApothecaryMultiple(InjuryResult injuryResult) {
		injuryResult.report(step);

		injuryResult.report(step);
		injuryResult.setAlreadyReported(false);
		injuryResult.passedRegeneration();
		injuryResult.report(step);
		injuryResult.report(step);
	}

	private List<SkipInjuryParts> reportedSkips(int expectedReports) {
		ArgumentCaptor<SkipInjuryParts> captor = ArgumentCaptor.forClass(SkipInjuryParts.class);
		verify(reportInjury, times(expectedReports)).init(any(), captor.capture());
		return captor.getAllValues();
	}
}
