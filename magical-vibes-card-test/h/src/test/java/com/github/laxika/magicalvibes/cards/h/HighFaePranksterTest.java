package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Maro;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HighFaePrankster.class, GrizzlyBears.class, HillGiant.class, Maro.class, Unsummon.class})
class HighFaePranksterTest extends BaseCardTest {

    @Test
    void perpetuallyExchangesBasePowerOfTwoTargetCreatures() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        castPrankster();

        harness.handleListChoice(player1,
                "Perpetually exchange target creature's base power with another target creature's base power.");
        harness.handlePermanentChosen(player1, bear.getId());
        harness.handlePermanentChosen(player1, giant.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, giant)).isEqualTo(3);
    }

    @Test
    void canDeclineTheOptionalEtbChoice() {
        castPrankster();

        harness.handleListChoice(player1, "Choose no modes");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, findPermanent(player1, "High Fae Prankster"))).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, findPermanent(player1, "High Fae Prankster"))).isEqualTo(4);
    }

    @Test
    void perpetuallySetsPranksterToFourOne() {
        castPrankster();

        harness.handleListChoice(player1,
                "High Fae Prankster perpetually has base power and toughness 4/1.");
        harness.passBothPriorities();

        Permanent prankster = findPermanent(player1, "High Fae Prankster");
        assertThat(gqs.getEffectivePower(gd, prankster)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, prankster)).isEqualTo(1);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("A Clone of the 4/1 Prankster copies its printed 1/4, not the perpetual change (CR 707.2)")
    @CardUsed(com.github.laxika.magicalvibes.cards.c.Clone.class)
    void cloneCopiesPrintedPowerAndToughness() {
        castPrankster();
        harness.handleListChoice(player1,
                "High Fae Prankster perpetually has base power and toughness 4/1.");
        harness.passBothPriorities();
        Permanent prankster = findPermanent(player1, "High Fae Prankster");

        harness.castFromHand(player1, new com.github.laxika.magicalvibes.cards.c.Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, prankster.getId());
        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() instanceof com.github.laxika.magicalvibes.cards.c.Clone)
                .findFirst().orElseThrow();

        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, prankster)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, prankster)).isEqualTo(1);
    }

    private void castPrankster() {
        harness.castFromHand(player1, new HighFaePrankster(), "{2}{U}{B}");
        harness.passBothPriorities();
    }

    @Test
    void exchangesCharacteristicDefinedBasePowerAndOverridesItPerpetually() {
        Permanent maro = harness.addToBattlefieldAndReturn(player1, new Maro());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        harness.enterBattlefieldAndReturn(player1, new HighFaePrankster());

        harness.handleListChoice(player1,
                "Perpetually exchange target creature's base power with another target creature's base power.");
        harness.handlePermanentChosen(player1, maro.getId());
        harness.handlePermanentChosen(player1, giant.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, maro)).isEqualTo(4);
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, maro)).isEqualTo(2);
    }

    @Test
    void exchangeDoesNothingWhenOneTargetLeavesBeforeResolution() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        castPrankster();
        harness.handleListChoice(player1,
                "Perpetually exchange target creature's base power with another target creature's base power.");
        harness.handlePermanentChosen(player1, bear.getId());
        harness.handlePermanentChosen(player1, giant.getId());

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, giant.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInHand(player2, "Hill Giant");
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);
    }

    @Test
    void fourOneModePersistsAfterReturningToHandAndBeingRecast() {
        castPrankster();
        harness.handleListChoice(player1,
                "High Fae Prankster perpetually has base power and toughness 4/1.");
        harness.passBothPriorities();
        Permanent prankster = findPermanent(player1, "High Fae Prankster");

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, prankster.getId());
        harness.assertInHand(player1, "High Fae Prankster");
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Choose no modes");
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "High Fae Prankster");
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(1);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("A Clone whose base power was exchanged while it was a copy keeps the new base power in hand")
    @CardUsed(com.github.laxika.magicalvibes.cards.c.Clone.class)
    void exchangedBasePowerStaysWithTheCopyingCard() {
        var clone = new com.github.laxika.magicalvibes.cards.c.Clone();
        Permanent copy = cloneOfOpposingBears(clone);
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        castPrankster();
        harness.handleListChoice(player1,
                "Perpetually exchange target creature's base power with another target creature's base power.");
        harness.handlePermanentChosen(player1, copy.getId());
        harness.handlePermanentChosen(player1, giant.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(3);

        harness.getPermanentRemovalService().removePermanentToHand(gd, copy);

        assertThat(gqs.getEffectiveCardPower(gd, clone)).isEqualTo(3);
    }

    /** A Clone card on {@code player1}'s battlefield as a copy of the Grizzly Bears of {@code player2}. */
    private Permanent cloneOfOpposingBears(com.github.laxika.magicalvibes.cards.c.Clone clone) {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, clone, "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() == clone).findFirst().orElseThrow();
    }

    @Test
    @org.junit.jupiter.api.DisplayName("The exchange isn't offered with only one creature to target (CR 700.2b)")
    void exchangeNeedsTwoTargets() {
        castPrankster();

        assertThat(gd.interaction.activeInteraction(
                com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice.class).options())
                .containsExactly("High Fae Prankster perpetually has base power and toughness 4/1.", "Choose no modes",
                        "Done");
    }
}
