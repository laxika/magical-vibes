package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Castle.class, GrizzlyBears.class, Caltrops.class, Opalescence.class})
class CastleTest extends BaseCardTest {
    @Test
    @DisplayName("Casting puts it on the stack")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new Castle(), "{3}{W}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);
    }
    @Test
    @DisplayName("Untapped creature you control gets +0/+2")
    void untappedOwnCreatureGetsBoost() {
        harness.addToBattlefield(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(bears.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
    }

    @Test
    @CardUsed(Opalescence.class)
    void buffsItselfWhenItBecomesACreature() {
        harness.addToBattlefield(player1, new Opalescence());
        Permanent castle = harness.addToBattlefieldAndReturn(player1, new Castle());

        assertThat(gqs.isCreature(gd, castle)).isTrue();
        assertThat(gqs.getEffectivePower(gd, castle)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, castle)).isEqualTo(6);
    }

    @Test
    @CardUsed(Opalescence.class)
    void animatedCastleLosesItsOwnBonusWhenTapped() {
        harness.addToBattlefield(player1, new Opalescence());
        Permanent castle = harness.addToBattlefieldAndReturn(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castle.tap();

        assertThat(gqs.getEffectivePower(gd, castle)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, castle)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);

        castle.untap();

        assertThat(gqs.getEffectiveToughness(gd, castle)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
    }

    @Test
    @DisplayName("Tapped creature you control does not get the boost")
    void tappedOwnCreatureNoBoost() {
        harness.addToBattlefield(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.tap();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boost is removed when the creature taps and restored when it untaps")
    void boostFollowsTapState() {
        harness.addToBattlefield(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);

        bears.tap();
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);

        bears.untap();
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
    }

    @Test
    @DisplayName("Does not buff opponent's untapped creatures")
    void doesNotBuffOpponentCreatures() {
        harness.addToBattlefield(player1, new Castle());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, opponentBears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentBears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not buff an untapped noncreature permanent")
    void doesNotBuffNoncreaturePermanents() {
        harness.addToBattlefield(player1, new Castle());
        Permanent caltrops = harness.addToBattlefieldAndReturn(player1, new Caltrops());

        assertThat(gqs.getEffectivePower(gd, caltrops)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, caltrops)).isEqualTo(0);
    }

    @Test
    @DisplayName("Bonus is removed when Castle leaves the battlefield")
    void bonusRemovedWhenSourceLeaves() {
        Permanent castle = harness.addToBattlefieldAndReturn(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(castle);

        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }
    @Test
    @DisplayName("Static bonus survives end-of-turn modifier reset")
    void staticBonusSurvivesEndOfTurnReset() {
        harness.addToBattlefield(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
    }

    @Test
    @DisplayName("Multiple Castles stack their bonuses")
    void multipleCastlesStackBonuses() {
        harness.addToBattlefield(player1, new Castle());
        harness.addToBattlefield(player1, new Castle());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(6);
    }
}
