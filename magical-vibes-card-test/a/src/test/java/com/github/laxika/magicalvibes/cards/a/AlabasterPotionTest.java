package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlabasterPotion.class, GrizzlyBears.class, LightningBolt.class, ChandraNalaar.class, FutureSight.class,
        YawgmothsWill.class, HowlingMine.class, Unsummon.class})
class AlabasterPotionTest extends BaseCardTest {

    @Nested
    @DisplayName("Mode 0: Target player gains X life")
    class GainLifeMode {

        @Test
        @DisplayName("With X = 0 the target player gains no life")
        void zeroXGainsNoLife() {
            harness.setLife(player1, 12);
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 2);

            harness.castModalInstantForX(player1, 0, 0, 0, player1.getId());
            harness.passBothPriorities();

            harness.assertLife(player1, 12);
            harness.assertInGraveyard(player1, "Alabaster Potion");
        }

        @Test
        @DisplayName("Target player gains X life for X paid")
        void targetPlayerGainsXLife() {
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);
            int before = gd.playerLifeTotals.get(player2.getId());

            harness.castModalInstantForX(player1, 0, 0, 3, player2.getId());
            harness.passBothPriorities();

            harness.assertLife(player2, before + 3);
        }

        @Test
        @DisplayName("Cannot target a creature with the gain-life mode")
        void cannotTargetCreature() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);

            assertThatThrownBy(() -> harness.castModalInstantForX(player1, 0, 0, 3, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("Mode 1: Prevent the next X damage to any target")
    class PreventDamageMode {

        @Test
        @DisplayName("Can't target a noncreature artifact with the prevention mode")
        void cannotTargetNoncreatureArtifact() {
            Permanent mine = harness.addToBattlefieldAndReturn(player2, new HowlingMine());
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);

            assertThatThrownBy(() -> harness.castModalInstantForX(player1, 0, 1, 3, mine.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Does nothing when the targeted creature leaves the battlefield in response")
        void doesNothingWhenTargetLeaves() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AlabasterPotion(), new Unsummon()));
            harness.addMana(player1, ManaColor.WHITE, 5);
            harness.addMana(player1, ManaColor.BLUE, 1);

            harness.castModalInstantForX(player1, 0, 1, 3, bears.getId());
            harness.castInstant(player1, 0, bears.getId());
            harness.passBothPriorities();
            harness.assertInHand(player2, "Grizzly Bears");
            harness.passBothPriorities();

            harness.assertInGraveyard(player1, "Alabaster Potion");
            assertThat(gd.permanentDamagePreventionShield(bears.getId())).isZero();
            assertThat(gd.playerDamagePreventionShields()).isEmpty();
        }

        @Test
        @DisplayName("Unused prevention carries over to the next damage event")
        void unusedPreventionCarriesOverToTheNextDamageEvent() {
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setLife(player2, 20);
            harness.setHand(player1, List.of(new AlabasterPotion(), new LightningBolt(), new LightningBolt()));
            harness.addMana(player1, ManaColor.WHITE, 2);
            harness.addMana(player1, ManaColor.COLORLESS, 4);
            harness.addMana(player1, ManaColor.RED, 2);

            harness.castModalInstantForX(player1, 0, 1, 4, player2.getId());
            harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
            harness.castInstant(player1, 0, player2.getId());
            harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
            harness.assertLife(player2, 20);

            harness.castInstant(player1, 0, player2.getId());
            harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
            harness.assertLife(player2, 18);
        }

        @Test
        @DisplayName("A shielded 2/2 survives 3 damage when 2 of it is prevented")
        void creatureSurvivesWhenOnlyOneDamageGetsThrough() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AlabasterPotion(), new LightningBolt()));
            harness.addMana(player1, ManaColor.WHITE, 4);
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castModalInstantForX(player1, 0, 1, 2, bears.getId());
            harness.passBothPriorities();
            harness.castInstant(player1, 0, bears.getId());
            harness.passBothPriorities();

            harness.assertOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.permanentDamagePreventionShield(bears.getId())).isZero();
        }

        @Test
        @DisplayName("With X = 0 no damage is prevented")
        void zeroXPreventsNoDamage() {
            harness.setLife(player2, 20);
            harness.setHand(player1, List.of(new AlabasterPotion(), new LightningBolt()));
            harness.addMana(player1, ManaColor.WHITE, 2);
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castModalInstantForX(player1, 0, 1, 0, player2.getId());
            harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
            harness.castInstant(player1, 0, player2.getId());
            harness.passBothPriorities();

            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("An unused shield expires at end of turn")
        void unusedShieldExpiresAtEndOfTurn() {
            harness.setLife(player2, 20);
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);
            harness.castModalInstantForX(player1, 0, 1, 3, player2.getId());
            harness.passBothPriorities();

            harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
            harness.setHand(player2, List.of(new LightningBolt()));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.castInstant(player2, 0, player2.getId());
            harness.passBothPriorities();

            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("Adds an X-damage prevention shield to a target creature")
        void shieldOnCreature() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);

            harness.castModalInstantForX(player1, 0, 1, 2, bears.getId());
            harness.passBothPriorities();

            assertThat(gd.permanentDamagePreventionShield(bears.getId())).isEqualTo(2);
        }

        @Test
        @DisplayName("Adds an X-damage prevention shield to a target player")
        void shieldOnPlayer() {
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);

            harness.castModalInstantForX(player1, 0, 1, 3, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isEqualTo(3);
        }

        @Test
        @DisplayName("Prevents combat damage to the targeted player")
        void preventsCombatDamageToTargetPlayer() {
            harness.setLife(player2, 20);
            Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);

            harness.castModalInstantForX(player1, 0, 1, 2, player2.getId());
            harness.passBothPriorities();

            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
            resolveCombat();

            harness.assertLife(player2, 20);
            assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isZero();
        }

        @Test
        @DisplayName("Prevents damage to a targeted planeswalker")
        void preventsDamageToTargetPlaneswalker() {
            Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
            chandra.setCounterCount(CounterType.LOYALTY, 6);
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 5);

            harness.castModalInstantForX(player1, 0, 1, 3, chandra.getId());
            harness.passBothPriorities();

            harness.setHand(player1, List.of(new LightningBolt()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castInstant(player1, 0, chandra.getId());
            harness.passBothPriorities();

            assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        }

        @Test
        @DisplayName("Prevents only the next X noncombat damage to the targeted player")
        void preventsOnlyNextXNoncombatDamage() {
            harness.setLife(player2, 20);
            harness.setHand(player1, List.of(new AlabasterPotion()));
            harness.addMana(player1, ManaColor.WHITE, 4);

            harness.castModalInstantForX(player1, 0, 1, 2, player2.getId());
            harness.passBothPriorities();

            harness.setHand(player1, List.of(new LightningBolt()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castInstant(player1, 0, player2.getId());
            harness.passBothPriorities();

            harness.assertLife(player2, 19);
            assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isZero();
        }
    }

    @Nested
    @DisplayName("Cast from outside the hand")
    class CastFromOutsideTheHand {

        private AlabasterPotion exiledPotion(boolean free) {
            AlabasterPotion potion = new AlabasterPotion();
            harness.setExile(player1, List.of(potion));
            gd.grantExilePlayPermission(potion.getId(), player1.getId(), Duration.PERMANENT);
            gd.setExilePlayWithoutPayingManaCost(potion.getId(), free);
            return potion;
        }

        @Test
        @DisplayName("A cast from exile announces X beside its mode and pays it")
        void castFromExileAnnouncesX() {
            AlabasterPotion potion = exiledPotion(false);
            harness.addMana(player1, ManaColor.WHITE, 5);
            int before = gd.playerLifeTotals.get(player2.getId());

            harness.castModalFromExileForX(player1, potion.getId(), 0, 3, player2.getId(), List.of());
            harness.passBothPriorities();

            harness.assertLife(player2, before + 3);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("A cast from exile pays no X for its mode when it announces none")
        void castFromExileDoesNotPayItsModeAsX() {
            AlabasterPotion potion = exiledPotion(false);
            harness.addMana(player1, ManaColor.WHITE, 2);

            harness.castFromExilePaying(player1, potion.getId(), player2.getId(), CastCostChoices.NONE);
            harness.passBothPriorities();

            harness.assertInGraveyard(player1, "Alabaster Potion");
            assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isZero();
        }

        @Test
        @DisplayName("A cast from exile can't announce an X it can't pay")
        void castFromExileCantAnnounceAnUnpayableX() {
            AlabasterPotion potion = exiledPotion(false);
            harness.addMana(player1, ManaColor.WHITE, 4);

            assertThatThrownBy(() -> harness.castModalFromExileForX(player1, potion.getId(), 0, 3,
                    player2.getId(), List.of())).isInstanceOf(IllegalStateException.class);
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(potion);
        }

        @Test
        @DisplayName("A cast from exile without paying its mana cost can announce only X = 0")
        void freeCastFromExileAnnouncesOnlyZero() {
            AlabasterPotion potion = exiledPotion(true);

            assertThatThrownBy(() -> harness.castModalFromExileForX(player1, potion.getId(), 1, 2,
                    player2.getId(), List.of())).isInstanceOf(IllegalStateException.class);

            harness.castModalFromExileForX(player1, potion.getId(), 1, 0, player2.getId(), List.of());
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Alabaster Potion");
        }

        @Test
        @DisplayName("A cast from the top of the library announces X beside its mode and pays it")
        void castFromLibraryTopAnnouncesX() {
            harness.addToBattlefield(player1, new FutureSight());
            gd.playerDecks.get(player1.getId()).addFirst(new AlabasterPotion());
            harness.addMana(player1, ManaColor.WHITE, 4);

            harness.castModalFromLibraryTopForX(player1, 1, 2, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isEqualTo(2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("A cast from the graveyard announces X beside its mode and pays it")
        void castFromGraveyardAnnouncesX() {
            harness.setHand(player1, List.of(new YawgmothsWill()));
            harness.setGraveyard(player1, List.of(new AlabasterPotion()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.BLACK, 3);
            harness.castAndResolveSorcery(player1, 0, List.of());
            harness.addMana(player1, ManaColor.WHITE, 4);
            int before = gd.playerLifeTotals.get(player1.getId());

            harness.castModalFromGraveyardForX(player1, 0, 0, 2, player1.getId(), List.of());
            harness.passBothPriorities();

            harness.assertLife(player1, before + 2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }
    }
}
