package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.cards.c.Cobblebrute;
import com.github.laxika.magicalvibes.cards.d.DramaticRescue;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AzorsElocutors.class, AnnihilatingFire.class, Cobblebrute.class, DramaticRescue.class})
class AzorsElocutorsTest extends BaseCardTest {

    @Test
    @DisplayName("Adds a filibuster counter at upkeep and wins at five counters")
    void addsCounterAndWinsAtFive() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 4);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(5);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Damage from one source removes one filibuster counter")
    void damageRemovesOneCounterPerSource() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 3);
        harness.setHand(player2, List.of(new AnnihilatingFire()));
        harness.addMana(player2, ManaColor.RED, 3);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not win with fewer than five counters")
    void doesNotWinBelowFiveCounters() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 3);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(4);
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("An opponent's upkeep neither adds a counter nor wins the game")
    void opponentUpkeepDoesNotAddCounterOrWin() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 5);

        advanceToUpkeep(player2);
        assertThat(gd.stack).isEmpty();
        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(5);
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Damage in response to the upkeep ability keeps it from reaching five counters")
    void damageInResponseToUpkeepPreventsFifthCounterWin() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 4);
        harness.setHand(player2, List.of(new AnnihilatingFire()));

        advanceToUpkeep(player1);
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.passBothPriorities();
        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(3);
        harness.passBothPriorities();

        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(4);
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Damage to an opponent does not remove a counter")
    void damageToOpponentDoesNotRemoveCounter() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 3);
        harness.setHand(player1, List.of(new AnnihilatingFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Damage from your own source triggers the removal even with no counters")
    void damageFromOwnSourceTriggersEvenWithoutCounters() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        harness.setHand(player1, List.of(new AnnihilatingFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player1.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isZero();
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("Combat damage from one attacker removes only one counter however much it deals")
    void combatDamageFromOneAttackerRemovesOneCounter() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 3);
        addCreatureReady(player2, new Cobblebrute());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of());
        resolveCombat(player2);
        resolveAllTriggers();

        harness.assertLife(player1, 15);
        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(2);
    }

    @Test
    @DisplayName("Two attackers dealing combat damage at the same time remove two counters")
    void simultaneousCombatDamageRemovesOneCounterForEachSource() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 3);
        addCreatureReady(player2, new Cobblebrute());
        addCreatureReady(player2, new Cobblebrute());

        declareAttackersAndPrepareBlockers(player2, List.of(0, 1));
        gs.declareBlockers(gd, player1, List.of());
        resolveCombat(player2);
        resolveAllTriggers();

        harness.assertLife(player1, 10);
        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(1);
    }

    @Test
    @DisplayName("Wins if it left the battlefield with five counters before the upkeep ability resolves")
    void winsWithLastKnownCounters() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 5);
        harness.setHand(player1, List.of(new DramaticRescue()));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, elocutors.getId());
        harness.assertNotOnBattlefield(player1, "Azor's Elocutors");
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Counters on different copies are not added together")
    void countersOnDifferentCopiesDoNotCombine() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        first.setCounterCount(CounterType.FILIBUSTER, 2);
        second.setCounterCount(CounterType.FILIBUSTER, 2);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(3);
        assertThat(second.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(3);
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("One ability that tells its source to deal damage to you twice removes two counters (CR 603.2c)")
    void damageOfTwoInstructionsOfOneAbilityRemovesTwoCounters() {
        Permanent elocutors = harness.addToBattlefieldAndReturn(player1, new AzorsElocutors());
        elocutors.setCounterCount(CounterType.FILIBUSTER, 4);
        GrizzlyBears bears = new GrizzlyBears();
        bears.addActivatedAbility(new ActivatedAbility(false, "{0}", List.of(
                DealDamageEffect.to(Subjects.eachOpponent(), 1), DealDamageEffect.to(Subjects.eachOpponent(), 1)),
                "{0}: This creature deals 1 damage to each opponent. Then it deals 1 damage to each opponent."));
        addCreatureReady(player2, bears);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        assertThat(elocutors.getCounterCount(CounterType.FILIBUSTER)).isEqualTo(2);
    }
}
