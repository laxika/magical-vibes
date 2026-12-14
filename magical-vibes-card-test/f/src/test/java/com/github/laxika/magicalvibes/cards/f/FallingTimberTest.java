package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AlphaKavu;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.m.MeteorCrater;
import com.github.laxika.magicalvibes.cards.s.SilverDrake;
import com.github.laxika.magicalvibes.cards.s.SlingshotGoblin;
import com.github.laxika.magicalvibes.cards.u.UnderworldBreach;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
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

@CardUsed({FallingTimber.class, AlphaKavu.class, MeteorCrater.class, SilverDrake.class, SlingshotGoblin.class})
class FallingTimberTest extends BaseCardTest {

    @Test
    void preventsCombatDamageByTargetCreature() {
        Permanent target = addCreatureReady(player2, new AlphaKavu());
        addCreatureReady(player2, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        harness.castAndResolveInstant(player1, 0, target.getId());
        declareAttackers(player2, List.of(0, 1));
        resolveCombat(player2);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    void kickedFallingTimberPreventsCombatDamageByTwoTargetCreaturesAndSacrificesLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
        Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
        Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .targetIds(List.of(firstTarget.getId(), secondTarget.getId()))
                .pay(CostPayment.permanent(CostId.SACRIFICE, land.getId()))
                .kicked(true).build());
        harness.passBothPriorities();
        declareAttackers(player2, List.of(0, 1));
        resolveCombat(player2);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        harness.assertInGraveyard(player1, "Meteor Crater");
    }

    @Test
    void kickedFallingTimberRequiresAnotherTargetCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
        Permanent target = addCreatureReady(player2, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .targetIds(List.of(target.getId(), target.getId()))
                .pay(CostPayment.permanent(CostId.SACRIFICE, land.getId())).kicked(true)
                .build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotTargetNonCreaturePermanent() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new MeteorCrater());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }

    @Test
    void preventsCombatDamageButNotNoncombatDamageByTargetCreature() {
        Permanent source = addCreatureReady(player2, new SlingshotGoblin());
        Permanent target = addCreatureReady(player2, new SilverDrake());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        harness.castAndResolveInstant(player1, 0, source.getId());

        harness.addMana(player2, ManaColor.RED, 1);
        harness.activateAbility(player2, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(source.isTapped()).isTrue();
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    void preventsTargetCreatureCombatDamageToABlocker() {
        Permanent attacker = addCreatureReady(player2, new AlphaKavu());
        Permanent blocker = addCreatureReady(player1, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        harness.castAndResolveInstant(player1, 0, attacker.getId());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        assertThat(blocker.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(blocker);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(attacker);
    }

    @Test
    void kickerRequiresSacrificingALand() {
        Permanent nonland = addCreatureReady(player1, new AlphaKavu());
        Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
        Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .targetIds(List.of(firstTarget.getId(), secondTarget.getId()))
                .pay(CostPayment.permanent(CostId.SACRIFICE, nonland.getId()))
                .kicked(true).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(nonland);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void kickedSpellStillPreventsDamageByRemainingLegalTarget() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
        Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
        Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
        addCreatureReady(player2, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .targetIds(List.of(firstTarget.getId(), secondTarget.getId()))
                .pay(CostPayment.permanent(CostId.SACRIFICE, land.getId()))
                .kicked(true).build());
        gd.playerBattlefields.get(player2.getId()).remove(firstTarget);
        gd.playerGraveyards.get(player2.getId()).add(firstTarget.getCard());
        harness.passBothPriorities();
        declareAttackers(player2, List.of(0, 1));
        resolveCombat(player2);

        harness.assertLife(player1, 18);
        harness.assertInGraveyard(player1, "Meteor Crater");
    }

    @Test
    void preventsDamageByTargetBlockerWithoutPreventingDamageToIt() {
        Permanent attacker = addCreatureReady(player2, new AlphaKavu());
        Permanent blocker = addCreatureReady(player1, new AlphaKavu());
        harness.setHand(player1, List.of(new FallingTimber()));
        addBaseMana();

        harness.castAndResolveInstant(player1, 0, blocker.getId());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        assertThat(attacker.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(attacker);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(blocker);
        harness.assertInGraveyard(player1, "Alpha Kavu");
        harness.assertLife(player1, 20);
    }

    private void addBaseMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Nested
    @DisplayName("Cast without paying its mana cost")
    @CardUsed({FallingTimber.class, AlphaKavu.class, MeteorCrater.class, BloodbraidElf.class})
    class FreeCast {

        @Test
        @DisplayName("A cascade cast offers the sacrifice-a-land kicker before its targets and sacrifices the chosen land")
        void cascadeCastIsKickedBySacrificingALand() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
            Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
            Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setLibrary(player1, List.of(new FallingTimber()));
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, firstTarget.getId());
            harness.handlePermanentChosen(player1, secondTarget.getId());
            harness.handlePermanentChosen(player1, land.getId());

            harness.assertInGraveyard(player1, "Meteor Crater");
            assertThat(gd.stack.getLast().getCard()).isInstanceOf(FallingTimber.class);
            assertThat(gd.stack.getLast().isKicked()).isTrue();
        }
    }

    @Nested
    @DisplayName("Kicked from exile")
    @CardUsed({FallingTimber.class, AlphaKavu.class, MeteorCrater.class})
    class KickedFromExile {

        @Test
        @DisplayName("Cast with a play permission, it is kicked by sacrificing a land and takes two targets")
        void castFromExileIsKickedBySacrificingALand() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
            Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
            Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
            FallingTimber fallingTimber = new FallingTimber();
            harness.setExile(player1, List.of(fallingTimber));
            gd.grantExilePlayPermission(fallingTimber.getId(), player1.getId(), Duration.PERMANENT);
            addBaseMana();

            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .targetIds(List.of(firstTarget.getId(), secondTarget.getId()))
                    .fromExileCardId(fallingTimber.getId()).kicked(true)
                    .pay(CostPayment.permanent(CostId.SACRIFICE, land.getId())).build());
            harness.passBothPriorities();
            declareAttackers(player2, List.of(0, 1));
            resolveCombat(player2);

            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
            harness.assertInGraveyard(player1, "Meteor Crater");
        }

        @Test
        @DisplayName("Cast with a play permission and kicked, it can't be cast with only one target")
        void kickedCastFromExileNeedsTwoTargets() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
            Permanent target = addCreatureReady(player2, new AlphaKavu());
            addCreatureReady(player2, new AlphaKavu());
            FallingTimber fallingTimber = new FallingTimber();
            harness.setExile(player1, List.of(fallingTimber));
            gd.grantExilePlayPermission(fallingTimber.getId(), player1.getId(), Duration.PERMANENT);
            addBaseMana();

            assertThatThrownBy(() -> new PlayCardRequestDispatchService(gs).dispatch(gd, player1,
                    PlayCardRequest.forCard(0).targetId(target.getId()).fromExileCardId(fallingTimber.getId())
                            .kicked(true).pay(CostPayment.permanent(CostId.SACRIFICE, land.getId())).build()))
                    .isInstanceOf(IllegalStateException.class);

            harness.assertOnBattlefield(player1, "Meteor Crater");
            assertThat(gd.findExiledCard(fallingTimber.getId())).isNotNull();
        }

        @Test
        @DisplayName("Cast with a play permission and not kicked, it can't take two targets and keeps its mana unpaid")
        void unkickedCastFromExileWithTwoTargetsIsRefusedBeforePaying() {
            Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
            Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
            FallingTimber fallingTimber = new FallingTimber();
            harness.setExile(player1, List.of(fallingTimber));
            gd.grantExilePlayPermission(fallingTimber.getId(), player1.getId(), Duration.PERMANENT);
            addBaseMana();

            assertThatThrownBy(() -> new PlayCardRequestDispatchService(gs).dispatch(gd, player1,
                    PlayCardRequest.forCard(0).targetIds(List.of(firstTarget.getId(), secondTarget.getId()))
                            .fromExileCardId(fallingTimber.getId()).kicked(false).build()))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
            assertThat(gd.findExiledCard(fallingTimber.getId())).isNotNull();
            assertThat(gd.stack).isEmpty();
        }
    }

    @Nested
    @DisplayName("Escaped with Underworld Breach")
    @CardUsed({FallingTimber.class, AlphaKavu.class, MeteorCrater.class, SilverDrake.class, UnderworldBreach.class})
    class EscapedWithUnderworldBreach {

        @Test
        @DisplayName("Kicked by sacrificing the land named for the kicker, it takes two targets beside escape's exiles")
        void kickedBySacrificingALandBesideEscape() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
            Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
            Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
            prepareEscape();

            dispatch(escapeRequest(List.of(firstTarget.getId(), secondTarget.getId()))
                    .withPayment(CostPayment.permanents(CostId.KICKER, List.of(land.getId()))));
            harness.passBothPriorities();
            declareAttackers(player2, List.of(0, 1));
            resolveCombat(player2);

            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
            harness.assertInGraveyard(player1, "Meteor Crater");
            assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(3);
        }

        @Test
        @DisplayName("Kicked with no land named for the kicker, it is refused before anything is paid")
        void kickedWithoutAKickerLandIsRefused() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
            Permanent firstTarget = addCreatureReady(player2, new AlphaKavu());
            Permanent secondTarget = addCreatureReady(player2, new AlphaKavu());
            prepareEscape();

            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .targetIds(List.of(firstTarget.getId(), secondTarget.getId())).flashback(true).kicked(true)
                    .pay(CostPayment.permanent(CostId.SACRIFICE, land.getId()))
                    .pay(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(0, 1, 2))).build();
            assertThatThrownBy(() -> dispatch(request)).isInstanceOf(IllegalStateException.class);

            harness.assertOnBattlefield(player1, "Meteor Crater");
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
            assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        }

        private void prepareEscape() {
            harness.addToBattlefield(player1, new UnderworldBreach());
            harness.setGraveyard(player1, List.of(new FallingTimber(), new SilverDrake(), new SilverDrake(),
                    new SilverDrake()));
            addBaseMana();
        }

        /** Escapes the Falling Timber at graveyard index 0, exiling the three other cards, kicked. */
        private PlayCardRequest escapeRequest(List<java.util.UUID> targetIds) {
            return PlayCardRequest.forCard(0).targetIds(targetIds).flashback(true).kicked(true)
                    .pay(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(0, 1, 2))).build();
        }

        private void dispatch(PlayCardRequest request) {
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, request);
        }
    }
}
