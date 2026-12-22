package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdvanceScout.class, LotusPetal.class, MoggFanatic.class})
class AdvanceScoutTest extends BaseCardTest {

    @Test
    @DisplayName("{W}: target creature gains first strike until end of turn")
    void grantsFirstStrike() {
        addCreatureReady(player1, new AdvanceScout());
        Permanent target = addCreatureReady(player2, new MoggFanatic());
        Permanent otherCreature = addCreatureReady(player2, new MoggFanatic());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, otherCreature, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("The granted first strike wears off at end of turn")
    void firstStrikeWearsOff() {
        addCreatureReady(player1, new AdvanceScout());
        Permanent target = addCreatureReady(player1, new MoggFanatic());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("The ability can target creatures only")
    void cannotTargetNonCreature() {
        addCreatureReady(player1, new AdvanceScout());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new LotusPetal());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("The ability can be activated while Advance Scout is tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent scout = harness.addToBattlefieldAndReturn(player1, new AdvanceScout());
        scout.setSummoningSick(true);
        scout.tap();
        Permanent target = addCreatureReady(player1, new MoggFanatic());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(scout.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability can be activated repeatedly in a turn for different creatures")
    void canActivateRepeatedlyForDifferentCreatures() {
        Permanent scout = addCreatureReady(player1, new AdvanceScout());
        Permanent first = addCreatureReady(player1, new MoggFanatic());
        Permanent second = addCreatureReady(player2, new MoggFanatic());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, first.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, second.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, first, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(scout.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A creature granted first strike kills an equal blocker before it deals damage back")
    void grantedFirstStrikeAppliesInCombat() {
        Permanent attacker = addCreatureReady(player1, new MoggFanatic());
        addCreatureReady(player1, new AdvanceScout());
        Permanent blocker = addCreatureReady(player2, new MoggFanatic());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 1, null, attacker.getId());
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
    }

    @Test
    @DisplayName("The ability still resolves after Advance Scout leaves the battlefield")
    void abilityResolvesAfterScoutLeavesBattlefield() {
        Permanent scout = addCreatureReady(player1, new AdvanceScout());
        Permanent target = addCreatureReady(player1, new MoggFanatic());
        addCreatureReady(player1, new MoggFanatic());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.activateAbility(player1, 2, null, scout.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(scout);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
    }
}
