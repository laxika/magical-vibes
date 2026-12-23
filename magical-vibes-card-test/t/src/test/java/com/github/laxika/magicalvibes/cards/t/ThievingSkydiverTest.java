package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GildedLotus;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.cards.h.HeartlessSummoning;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThievingSkydiver.class, FountainOfYouth.class, GildedLotus.class, LeoninScimitar.class})
class ThievingSkydiverTest extends BaseCardTest {

    @Test
    void withoutKickerDoesNotTargetOrStealAnArtifact() {
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());

        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(equipment);
        assertThat(equipment.getAttachedTo()).isNull();
    }

    @Test
    void kickedStealsAnEligibleArtifactAndAttachesAnEquipment() {
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());

        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.ensurePriority(player1);
        harness.castKickedCreatureForX(player1, 0, 2, equipment.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent skydiver = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof ThievingSkydiver)
                .findFirst()
                .orElseThrow();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(equipment);
        assertThat(equipment.getAttachedTo()).isEqualTo(skydiver.getId());
    }

    @Test
    void kickedStealsAnEligibleNonEquipmentArtifactWithoutAttachingIt() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());

        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);
        harness.castKickedCreatureForX(player1, 0, 1, artifact.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artifact);
        assertThat(artifact.getAttachedTo()).isNull();
    }

    @Test
    void kickedCannotTargetAnArtifactWithManaValueAboveX() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new GildedLotus());

        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(2).kicked(true).build());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotKickWithZeroXEvenWhenAZeroManaArtifactIsAvailable() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castKickedCreature(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unkickedEntryDoesNotCreateAnArtifactTheftTrigger() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
    }

    @Test
    void canCastKickedWithoutAnyEligibleArtifactOnTheBattlefield() {
        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).kicked(true).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Thieving Skydiver");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void canAttachAnEquipmentAlreadyControlledByTheCaster() {
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.setHand(player1, List.of(new ThievingSkydiver()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        harness.castKickedCreatureForX(player1, 0, 1, equipment.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(harness.getPermanentId(player1, "Thieving Skydiver"));
    }

    @Nested
    @DisplayName("Cast from exile with a play permission")
    class FromExile {

        @Test
        @DisplayName("Kicked for X = 2, it pays {2} more and steals an artifact with mana value 2 or less")
        void kickedForTwoStealsAnArtifact() {
            Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
            ThievingSkydiver skydiver = exileWithPlayPermission();
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            dispatchFromExile(skydiver, 2, true);

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.stack.getLast().getXValue()).isEqualTo(2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, equipment.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).contains(equipment);
        }

        @Test
        @DisplayName("Kicked for X = 1 without paying its mana cost, it pays only the kicker's {1}")
        void kickedWithoutPayingManaCostPaysOnlyTheKicker() {
            Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
            ThievingSkydiver skydiver = exileWithPlayPermission();
            gd.grantExilePlayPermission(skydiver.getId(),
                    new ExilePlayPermissionEffect(player1.getId()).withWithoutPayingManaCost(true), null,
                    player1.getId(), Duration.PERMANENT);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            dispatchFromExile(skydiver, 1, true);

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.stack.getLast().getXValue()).isEqualTo(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, artifact.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).contains(artifact);
        }

        @Test
        @DisplayName("Kicked without the mana for its X, it is refused before anything is paid")
        void kickedWithoutManaForXIsRefused() {
            harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
            ThievingSkydiver skydiver = exileWithPlayPermission();
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            assertThatThrownBy(() -> dispatchFromExile(skydiver, 2, true))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(skydiver);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Not kicked, it is cast for its mana cost and steals nothing")
        void unkickedStealsNothing() {
            Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
            ThievingSkydiver skydiver = exileWithPlayPermission();
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            dispatchFromExile(skydiver, 0, false);
            harness.passBothPriorities();

            harness.assertOnBattlefield(player1, "Thieving Skydiver");
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(equipment);
        }

        private ThievingSkydiver exileWithPlayPermission() {
            ThievingSkydiver skydiver = new ThievingSkydiver();
            harness.setExile(player1, List.of(skydiver));
            gd.grantExilePlayPermission(skydiver.getId(), player1.getId(), Duration.PERMANENT);
            harness.forceActivePlayer(player1);
            harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            return skydiver;
        }

        private void dispatchFromExile(ThievingSkydiver skydiver, int xValue, boolean kicked) {
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .xValue(xValue).fromExileCardId(skydiver.getId()).kicked(kicked).build());
        }
    }

    @Nested
    @DisplayName("Cast by cascade")
    @CardUsed({BloodbraidElf.class})
    class CastByCascade {

        @Test
        @DisplayName("Its kicker's X is announced, then paid, and the kicked creature steals an artifact up to X")
        void kickedForAnnouncedX() {
            Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
            cascadeIntoSkydiver(2);

            harness.handleListChoice(player1, "Pay the kicker cost ({X})");
            // X can't be 0 and is at most what its caster's mana pays (CR 107.3a).
            PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            assertThat(x.minValue()).isEqualTo(1);
            assertThat(x.maxValue()).isEqualTo(2);
            harness.handleXValueChosen(player1, 2);

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Thieving Skydiver")
                    && entry.isKicked() && entry.getXValue() == 2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, equipment.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).contains(equipment);
        }

        @Test
        @DisplayName("Not paying its kicker, it is cast unkicked and steals nothing")
        void declinedKickerStealsNothing() {
            Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
            cascadeIntoSkydiver(2);

            harness.handleListChoice(player1, "Don't pay the kicker cost");

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Thieving Skydiver")
                    && !entry.isKicked());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player2.getId())).contains(equipment);
        }

        @Test
        @DisplayName("Without mana for X = 1, its kicker isn't offered")
        void kickerNotOfferedWithoutMana() {
            harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
            cascadeIntoSkydiver(0);

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Thieving Skydiver")
                    && !entry.isKicked());
        }

        private void cascadeIntoSkydiver(int colorlessMana) {
            harness.setLibrary(player1, List.of(new ThievingSkydiver()));
            harness.forceActivePlayer(player1);
            harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            if (colorlessMana > 0) {
                harness.addMana(player1, ManaColor.COLORLESS, colorlessMana);
            }
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);
        }
    }

    @Test
    @CardUsed({HeartlessSummoning.class})
    @DisplayName("A reduction the mana cost has no room for comes off the kicker's X")
    void unusedReductionComesOffKickerX() {
        harness.addToBattlefield(player1, new HeartlessSummoning());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new ThievingSkydiver()));
        // {1}{U} with X = 3 costs {4}{U}, reduced to {2}{U}.
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        harness.castKickedCreatureForX(player1, 0, 3, target.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
