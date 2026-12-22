package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DebilitatingInjury;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.r.RangersGuile;
import com.github.laxika.magicalvibes.cards.s.SummitProwler;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbzanCharm.class, DebilitatingInjury.class, Forest.class, FountainOfYouth.class, GrizzlyBears.class,
        HardenedScales.class, HillGiant.class, RangersGuile.class, SummitProwler.class})
class AbzanCharmTest extends BaseCardTest {

    private void addWBG() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }

    @Nested
    @DisplayName("Mode 0: Exile target creature with power 3 or greater")
    @CardUsed({AbzanCharm.class, DebilitatingInjury.class, GrizzlyBears.class, HillGiant.class, SummitProwler.class})
    class ExileMode {

        @Test
        @DisplayName("Exiles a creature with power 3")
        void exilesLargeCreature() {
            harness.addToBattlefield(player2, new HillGiant());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            harness.castInstant(player1, 0, 0, harness.getPermanentId(player2, "Hill Giant"));
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("Cannot target a creature with power 2")
        void cannotTargetSmallCreature() {
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            assertThatThrownBy(() -> harness.castInstant(
                    player1, 0, 0, harness.getPermanentId(player2, "Grizzly Bears")))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Exiles a creature whose power was raised to 3 or greater by counters")
        void exilesCreatureWithRaisedPower() {
            Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm(), new AbzanCharm()));
            addWBG();
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2}, List.of(bear.getId()));
            harness.passBothPriorities();
            harness.castInstant(player1, 0, 0, bear.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            harness.assertNotInGraveyard(player2, "Grizzly Bears");
            assertThat(gd.getPlayerExiledCards(player2.getId()))
                    .anyMatch(card -> card.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Does not exile a creature whose power drops below 3 before resolution")
        void doesNotExileCreatureWhosePowerDropped() {
            Permanent prowler = harness.addToBattlefieldAndReturn(player2, new SummitProwler());
            harness.setHand(player1, List.of(new AbzanCharm(), new DebilitatingInjury()));
            addWBG();
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.castInstant(player1, 0, 0, prowler.getId());
            harness.castEnchantment(player1, 0, prowler.getId());
            harness.passBothPriorities();
            assertThat(gqs.getEffectivePower(gd, prowler)).isEqualTo(2);
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            harness.assertOnBattlefield(player2, "Summit Prowler");
            harness.assertInGraveyard(player1, "Abzan Charm");
        }
    }

    @Test
    @DisplayName("Mode 1 draws two cards and loses 2 life")
    void drawsTwoCardsAndLosesLife() {
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new AbzanCharm()));
        addWBG();

        harness.castInstant(player1, 0, 1, null);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Nested
    @DisplayName("Mode 2: Distribute two +1/+1 counters among one or two target creatures")
    @CardUsed({AbzanCharm.class, FountainOfYouth.class, GrizzlyBears.class, HardenedScales.class, HillGiant.class,
            RangersGuile.class})
    class CounterMode {

        @Test
        @DisplayName("Puts one counter on each of two target creatures")
        void distributesCountersAmongTwoCreatures() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2},
                    List.of(first.getId(), second.getId()));
            harness.passBothPriorities();

            assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Puts both counters on one target creature when only one is chosen")
        void putsBothCountersOnOneCreature() {
            Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2}, List.of(bear.getId()));
            harness.passBothPriorities();

            assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Cannot target a noncreature permanent")
        void cannotTargetNoncreature() {
            Permanent fountain = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            assertThatThrownBy(() -> harness.castModalInstantWithModes(
                    player1, 0, 1, 1, new int[]{2}, List.of(fountain.getId())))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Can distribute counters between creatures controlled by different players")
        void canTargetBothPlayersCreatures() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2},
                    List.of(first.getId(), second.getId()));
            harness.passBothPriorities();

            assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Does not redistribute a counter when one target leaves the battlefield")
        void doesNotRedistributeCounterFromMissingTarget() {
            Permanent survivor = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            harness.setHand(player1, List.of(new AbzanCharm(), new AbzanCharm()));
            addWBG();
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2},
                    List.of(survivor.getId(), giant.getId()));
            harness.castInstant(player1, 0, 0, giant.getId());
            harness.passBothPriorities();
            harness.assertNotOnBattlefield(player2, "Hill Giant");
            harness.passBothPriorities();

            assertThat(survivor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Loses the counter of a target that gains hexproof in response")
        void doesNotRedistributeCounterFromHexproofTarget() {
            Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent opposing = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();
            harness.setHand(player2, List.of(new RangersGuile()));
            harness.addMana(player2, ManaColor.GREEN, 1);

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2},
                    List.of(opposing.getId(), own.getId()));
            harness.castInstant(player2, 0, opposing.getId());
            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(own.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(opposing.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Hardened Scales adds one counter to each target when the counters are split")
        void hardenedScalesAppliesToEachTarget() {
            harness.addToBattlefield(player1, new HardenedScales());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2},
                    List.of(first.getId(), second.getId()));
            harness.passBothPriorities();

            assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Hardened Scales adds only one counter when both counters go on one target")
        void hardenedScalesAppliesOnceToSingleTarget() {
            harness.addToBattlefield(player1, new HardenedScales());
            Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2}, List.of(bear.getId()));
            harness.passBothPriorities();

            assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        }

        @Test
        @DisplayName("Cannot choose the same creature twice")
        void cannotTargetSameCreatureTwice() {
            Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            assertThatThrownBy(() -> harness.castModalInstantWithModes(
                    player1, 0, 1, 1, new int[]{2}, List.of(bear.getId(), bear.getId())))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Cannot choose three target creatures")
        void cannotTargetThreeCreatures() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent third = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            assertThatThrownBy(() -> harness.castModalInstantWithModes(player1, 0, 1, 1, new int[]{2},
                    List.of(first.getId(), second.getId(), third.getId())))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Requires at least one target for the counter mode")
        void cannotChooseZeroTargets() {
            harness.setHand(player1, List.of(new AbzanCharm()));
            addWBG();

            assertThatThrownBy(() -> harness.castModalInstantWithModes(
                    player1, 0, 1, 1, new int[]{2}, List.of()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
