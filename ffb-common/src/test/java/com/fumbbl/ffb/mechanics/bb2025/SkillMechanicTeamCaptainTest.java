package com.fumbbl.ffb.mechanics.bb2025;

import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.model.skill.SkillDisplayInfo;
import com.fumbbl.ffb.skill.bb2025.special.TeamCaptain;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SkillMechanicTeamCaptainTest {

	private final Skill pro = mock(Skill.class);

	@Test
	void teamCaptainAndIncludedProDoNotCountAsAdvancements() {
		TeamCaptain teamCaptain = new TeamCaptain();
		teamCaptain.postConstruct();

		assertEquals(0, countAdvancements(teamCaptain, pro));
	}

	@Test
	void proCountsAsAdvancementWithoutTeamCaptain() {
		assertEquals(1, countAdvancements(pro));
	}

	private int countAdvancements(Skill... skills) {
		Player<?> player = mock(Player.class);
		when(player.skillInfos()).thenReturn(Arrays.stream(skills)
			.map(skill -> new SkillDisplayInfo("", SkillDisplayInfo.Category.PLAYER, skill))
			.collect(Collectors.toList()));
		return new SkillMechanic().countAdvancements(player);
	}
}
