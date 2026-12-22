package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.l.LeadByExample;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalothPup.class, LeadByExample.class, TurnToFrog.class})
class BalothPupTest extends BaseCardTest {

    @Test
    @DisplayName("Gains trample while it has a +1/+1 counter")
    void trampleIsGrantedByPlusOnePlusOneCounter() {
        Permanent balothPup = harness.addToBattlefieldAndReturn(player1, new BalothPup());

        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isFalse();

        balothPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isTrue();

        balothPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Other counter types do not enable trample")
    void otherCounterTypesDoNotGrantTrample() {
        Permanent balothPup = harness.addToBattlefieldAndReturn(player1, new BalothPup());
        balothPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 2);
        balothPup.setCounterCount(CounterType.CHARGE, 1);

        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isFalse();

        balothPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isTrue();

        balothPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isTrue();

        balothPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        assertThat(gqs.hasKeyword(gd, balothPup, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Only the Pup with a +1/+1 counter gains trample")
    void countersAndTrampleAreLocalToEachPup() {
        Permanent counteredPup = harness.addToBattlefieldAndReturn(player1, new BalothPup());
        Permanent otherPup = harness.addToBattlefieldAndReturn(player1, new BalothPup());
        Permanent opposingPup = harness.addToBattlefieldAndReturn(player2, new BalothPup());
        counteredPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, counteredPup, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, otherPup, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingPup, Keyword.TRAMPLE)).isFalse();

        opposingPup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, opposingPup, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, otherPup, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @CardUsed({BalothPup.class, LeadByExample.class})
    @DisplayName("A blocked Pup with a +1/+1 counter deals its excess combat damage to the defending player")
    void counteredPupTramplesOverBlocker() {
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player1, new BalothPup());
        Permanent blocker = addCreatureReady(player2, new BalothPup());
        harness.setHand(player1, List.of(new LeadByExample()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, List.of(attacker.getId()));

        attacker.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 1, player2.getId(), 3));

        harness.assertLife(player2, 17);
        harness.assertInGraveyard(player2, "Baloth Pup");
    }

    @Test
    @DisplayName("A blocked Pup without a +1/+1 counter deals no combat damage to the defending player")
    void pupWithoutCounterDoesNotTrample() {
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player1, new BalothPup());
        addCreatureReady(player2, new BalothPup());

        attacker.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Baloth Pup");
    }

    @Test
    @CardUsed({BalothPup.class, TurnToFrog.class})
    @DisplayName("A Pup that lost all abilities has no trample, even if it gets another +1/+1 counter")
    void losingAllAbilitiesRemovesTrample() {
        Permanent pup = harness.addToBattlefieldAndReturn(player1, new BalothPup());
        pup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, pup, Keyword.TRAMPLE)).isTrue();

        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, pup.getId());

        assertThat(gqs.hasKeyword(gd, pup, Keyword.TRAMPLE)).isFalse();

        pup.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        assertThat(gqs.hasKeyword(gd, pup, Keyword.TRAMPLE)).isFalse();
    }
}
