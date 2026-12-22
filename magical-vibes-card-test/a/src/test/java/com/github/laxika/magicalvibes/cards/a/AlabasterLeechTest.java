package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DaruHealer;
import com.github.laxika.magicalvibes.cards.m.MetathranZombie;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.h.HornedCheetah;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.t.TripNoose;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlabasterLeech.class, Abolish.class, ArdentSoldier.class, DaruHealer.class, HolyDay.class,
        HornedCheetah.class, Humble.class, MetathranZombie.class, Plains.class, TripNoose.class})
class AlabasterLeechTest extends BaseCardTest {

    @Nested
    @CardUsed({AlabasterLeech.class, ArdentSoldier.class, HolyDay.class, HornedCheetah.class})
    @DisplayName("White spells you cast cost {W} more")
    class OwnWhiteSpellsTaxed {

        @Test
        @DisplayName("A white creature cannot be cast without the additional {W}")
        void whiteSpellCostsMore() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            assertThatThrownBy(() -> harness.castFromHand(player1, new ArdentSoldier(), "{1}{W}"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("A white creature is castable with one extra white mana")
        void whiteSpellCastableWithTax() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            harness.castFromHand(player1, new ArdentSoldier(), "{1}{W}{W}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Colorless mana cannot pay the additional {W}")
        void whiteSpellTaxRequiresWhiteMana() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            assertThatThrownBy(() -> harness.castFromHand(player1, new ArdentSoldier(), "{2}{W}"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("A multicolored spell containing white is taxed")
        void multicoloredWhiteSpellIsTaxed() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            harness.castFromHand(player1, new HornedCheetah(), "{2}{G}{W}{W}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("A white noncreature spell is taxed")
        void whiteNoncreatureSpellIsTaxed() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            harness.castFromHand(player1, new HolyDay(), "{W}{W}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }
    }

    @Nested
    @CardUsed({AlabasterLeech.class, ArdentSoldier.class, MetathranZombie.class})
    @DisplayName("Only the controller's white spells are taxed")
    class OpponentAndNonWhiteNotTaxed {

        @Test
        @DisplayName("A non-white spell cast by the controller is not taxed")
        void nonWhiteSpellNotAffected() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            harness.castFromHand(player1, new MetathranZombie(), "{1}{U}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("An opponent's white spell is not taxed")
        void opponentWhiteSpellNotAffected() {
            harness.addToBattlefield(player1, new AlabasterLeech());

            harness.forceActivePlayer(player2);
            harness.forceStep(gd.currentStep);
            harness.clearPriorityPassed();

            harness.castFromHand(player2, new ArdentSoldier(), "{1}{W}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(0);
        }
    }

    @Test
    @DisplayName("The additional {W} is paid on top of an alternative cost that has no mana")
    @CardUsed({AlabasterLeech.class, Abolish.class, Plains.class, TripNoose.class})
    void taxAppliesToAlternativeCostWithoutMana() {
        harness.addToBattlefield(player1, new AlabasterLeech());
        var target = harness.addToBattlefieldAndReturn(player2, new TripNoose());
        harness.setHand(player1, List.of(new Abolish(), new Plains()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstantWithAlternateDiscards(player1, 0, target.getId(), 1, List.of());

        assertThat(gd.stack).hasSize(1);
        harness.assertInGraveyard(player1, "Plains");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A white morph card cast face down is a colorless spell, so it doesn't cost {W} more")
    @CardUsed({AlabasterLeech.class, DaruHealer.class})
    void faceDownWhiteCardIsNotTaxed() {
        harness.addToBattlefield(player1, new AlabasterLeech());
        harness.setHand(player1, List.of(new DaruHealer()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Alabaster Leech does not tax its own casting")
    void leechDoesNotTaxItsOwnCastingBeforeEnteringBattlefield() {
        harness.castFromHand(player1, new AlabasterLeech(), "{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Each Alabaster Leech adds its own {W} to a white spell's cost")
    void multipleLeechesEachAddWhiteManaToTheCost() {
        harness.addToBattlefield(player1, new AlabasterLeech());
        harness.addToBattlefield(player1, new AlabasterLeech());

        harness.castFromHand(player1, new HolyDay(), "{W}{W}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("An Alabaster Leech in the graveyard does not tax white spells")
    void leechInGraveyardDoesNotIncreaseCosts() {
        gd.playerGraveyards.get(player1.getId()).add(new AlabasterLeech());

        harness.castFromHand(player1, new HolyDay(), "{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("An Alabaster Leech that has lost all abilities does not tax white spells")
    @CardUsed({AlabasterLeech.class, HolyDay.class, Humble.class})
    void losingAllAbilitiesStopsTheWhiteSpellTax() {
        var leech = harness.addToBattlefieldAndReturn(player1, new AlabasterLeech());
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, leech.getId());

        assertThat(gqs.hasLostAllAbilities(gd, leech)).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.castFromHand(player1, new HolyDay(), "{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
