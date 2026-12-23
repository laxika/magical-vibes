package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LuxiorGiadasGift;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BasriDevotedPaladin.class, GrizzlyBears.class, LuxiorGiadasGift.class})
class BasriDevotedPaladinTest extends BaseCardTest {

    @Test
    @DisplayName("+1 puts a counter and grants vigilance to up to one target creature")
    void plusOneCountersAndGrantsVigilance() {
        addReadyBasri(3);
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("+1 may be activated without choosing a target")
    void plusOneCanHaveNoTarget() {
        Permanent basri = addReadyBasri(3);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(basri.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("-1 puts a counter on each creature that attacks this turn")
    void minusOneCountersAllAttackers() {
        addReadyBasri(2);
        Permanent firstAttacker = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondAttacker = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        declareAttackers(player2, List.of(
                gd.playerBattlefields.get(player2.getId()).indexOf(firstAttacker),
                gd.playerBattlefields.get(player2.getId()).indexOf(secondAttacker)));
        resolveAllTriggers();

        assertThat(firstAttacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondAttacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("-6 pumps your creatures and grants them flying until end of turn")
    void ultimatePumpsAndGrantsFlying() {
        addReadyBasri(6);
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FLYING)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opponentCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("+1 can't target a noncreature permanent")
    void plusOneCannotTargetNoncreature() {
        Permanent basri = addReadyBasri(3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(basri.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(basri.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("+1 vigilance expires at end of turn while the counter remains")
    void plusOneVigilanceExpires() {
        addReadyBasri(3);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(creature.getId()));
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.VIGILANCE)).isTrue();

        passToOpponentsUpkeep();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.VIGILANCE)).isFalse();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("-1 still puts counters on attackers after Basri leaves, but not on creatures that don't attack")
    void minusOneSurvivesBasriLeaving() {
        addReadyBasri(1);
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonattacker = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        harness.assertInGraveyard(player1, "Basri, Devoted Paladin");

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        resolveAllTriggers();

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(nonattacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("-1 doesn't trigger for an attack on a later turn")
    void minusOneExpiresAtEndOfTurn() {
        addReadyBasri(3);
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        passToOpponentsUpkeep();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(player2,
                List.of(gd.playerBattlefields.get(player2.getId()).indexOf(attacker))));

        assertThat(gd.stack).isEmpty();
        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("-6 doesn't affect a creature that arrives after it resolves and expires at end of turn")
    void ultimateIsLockedInAndExpires() {
        addReadyBasri(6);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        Permanent lateCreature = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, lateCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, lateCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, lateCreature, Keyword.FLYING)).isFalse();

        passToOpponentsUpkeep();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @CardUsed({BasriDevotedPaladin.class, LuxiorGiadasGift.class})
    @DisplayName("-6 gives Basri +2/+2 and flying while he is a creature")
    void ultimateAffectsBasriWhileHeIsACreature() {
        Permanent basri = addReadyBasri(7);
        Permanent luxior = harness.addToBattlefieldAndReturn(player1, new LuxiorGiadasGift());
        luxior.setAttachedTo(basri.getId());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(gqs.isCreature(gd, basri)).isTrue();
        assertThat(gqs.getEffectivePower(gd, basri)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, basri)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, basri, Keyword.FLYING)).isTrue();
    }

    private void passToOpponentsUpkeep() {
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);
    }

    private Permanent addReadyBasri(int loyalty) {
        Permanent permanent = new Permanent(new BasriDevotedPaladin());
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        permanent.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(permanent);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return permanent;
    }
}
