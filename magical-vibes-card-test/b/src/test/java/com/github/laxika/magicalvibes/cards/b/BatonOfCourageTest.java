package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.s.SolarArray;
import com.github.laxika.magicalvibes.cards.g.GoblinBrawler;
import com.github.laxika.magicalvibes.cards.g.GuardianIdol;
import com.github.laxika.magicalvibes.cards.l.LithoformEngine;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BatonOfCourage.class, GoblinBrawler.class, GuardianIdol.class, LithoformEngine.class,
        SolarArray.class})
class BatonOfCourageTest extends BaseCardTest {

    @Test
    @DisplayName("A copy of the spell enters without charge counters because no mana was spent to cast it")
    void copyOfTheSpellEntersWithoutChargeCounters() {
        harness.addToBattlefield(player1, new LithoformEngine());
        BatonOfCourage baton = new BatonOfCourage();
        harness.setHand(player1, List.of(baton));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castArtifact(player1, 0);

        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 2, null, baton.getId());
        resolveAllTriggers();

        List<Permanent> batons = findPermanents(player1, "Baton of Courage");
        assertThat(batons).hasSize(2);
        assertThat(batons).filteredOn(permanent -> !permanent.getCard().isToken())
                .singleElement()
                .satisfies(original -> assertThat(original.getCounterCount(CounterType.CHARGE)).isEqualTo(3));
        assertThat(batons).filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement()
                .satisfies(token -> assertThat(token.getCounterCount(CounterType.CHARGE)).isZero());
    }

    @Test
    void sunburstPutsOneChargeCounterForEachColorSpent() {
        harness.setHand(player1, List.of(new BatonOfCourage()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        Permanent baton = findPermanent(player1, "Baton of Courage");
        assertThat(baton.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    void sunburstCountsEachColorOnlyOnce() {
        harness.setHand(player1, List.of(new BatonOfCourage()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        Permanent baton = findPermanent(player1, "Baton of Courage");
        assertThat(baton.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    void sunburstIgnoresColorlessMana() {
        harness.setHand(player1, List.of(new BatonOfCourage()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        Permanent baton = findPermanent(player1, "Baton of Courage");
        assertThat(baton.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    void canCastDuringOpponentsTurnWithFlash() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.setHand(player1, List.of(new BatonOfCourage()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.passPriority(player2);

        harness.castArtifact(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void removesChargeCounterAndBoostsTargetCreatureUntilEndOfTurn() {
        Permanent baton = addReadyBaton(player1);
        baton.setCounterCount(CounterType.CHARGE, 1);
        Permanent creature = addCreatureReady(player2, new GoblinBrawler());

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(baton.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    void cannotActivateWithoutAChargeCounter() {
        addReadyBaton(player1);
        Permanent creature = addCreatureReady(player2, new GoblinBrawler());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotTargetANoncreaturePermanent() {
        Permanent baton = addReadyBaton(player1);
        baton.setCounterCount(CounterType.CHARGE, 1);
        Permanent noncreature = harness.addToBattlefieldAndReturn(player2, new GuardianIdol());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, noncreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addReadyBaton(Player player) {
        return addCreatureReady(player, new BatonOfCourage());
    }

    @Test
    void enteringWithoutBeingCastAddsNoSunburstCounters() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        Permanent baton = harness.enterBattlefieldAndReturn(player1, new BatonOfCourage());

        assertThat(baton.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void tappedBatonCanActivateRepeatedlyAndPaysBeforeResolution() {
        Permanent baton = harness.addToBattlefieldAndReturn(player1, new BatonOfCourage());
        baton.tap();
        baton.setCounterCount(CounterType.CHARGE, 2);
        Permanent creature = addCreatureReady(player1, new GoblinBrawler());

        harness.activateAbility(player1, 0, null, creature.getId());

        assertThat(baton.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);

        harness.activateAbility(player1, 0, null, creature.getId());

        assertThat(baton.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(baton.isTapped()).isTrue();
    }

    @Test
    void abilityStillResolvesAfterBatonLeavesBattlefield() {
        Permanent baton = addReadyBaton(player1);
        baton.setCounterCount(CounterType.CHARGE, 1);
        Permanent creature = addCreatureReady(player2, new GoblinBrawler());

        harness.activateAbility(player1, 0, null, creature.getId());
        gd.playerBattlefields.get(player1.getId()).remove(baton);
        gd.playerGraveyards.get(player1.getId()).add(baton.getCard());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    void counterIsNotRefundedWhenTargetLeavesBeforeResolution() {
        Permanent baton = addReadyBaton(player1);
        baton.setCounterCount(CounterType.CHARGE, 1);
        Permanent creature = addCreatureReady(player2, new GoblinBrawler());

        harness.activateAbility(player1, 0, null, creature.getId());
        gd.playerBattlefields.get(player2.getId()).remove(creature);
        gd.playerGraveyards.get(player2.getId()).add(creature.getCard());
        harness.passBothPriorities();

        assertThat(baton.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Each sunburst a Solar Array gives it counts the colors of mana spent again")
    void eachGrantedSunburstCountsAgain() {
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player1, new SolarArray());
            harness.activateAbility(player1, i, null, null);
            harness.handleListChoice(player1, ManaColor.WHITE.name());
        }
        harness.setHand(player1, List.of(new BatonOfCourage()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Baton of Courage").getCounterCount(CounterType.CHARGE)).isEqualTo(6);
    }
}
