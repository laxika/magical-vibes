package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.b.BlessingOfLeeches;
import com.github.laxika.magicalvibes.cards.c.ChildOfNight;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.v.VampireNighthawk;
import com.github.laxika.magicalvibes.cards.w.WildGrowth;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourceCardPower;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.EventValueAtLeast;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The damage a triggered ability has the permanent its trigger event was about deal (CR 608.2h). */
@CardUsed({GrizzlyBears.class, HillGiant.class, VampireNighthawk.class, BlessingOfLeeches.class, WildGrowth.class,
        Forest.class, ChildOfNight.class})
class DealDamageEffectTest extends BaseCardTest {

    @BeforeEach
    void setUpTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    /** Resolves {@code effects} as player 1's triggered ability whose trigger event was about {@code dealer}. */
    private StackEntry resolveDealtBy(Permanent dealer, UUID targetId, CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Dealt by its triggering permanent",
                List.of(effects), targetId, (UUID) null);
        entry.setTriggeringPermanentId(dealer.getId());
        entry.setTriggeringPermanentControllerId(player1.getId());
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    @Test
    @DisplayName("Excess damage counts the dealing permanent's deathtouch: 3 damage to a 3/3 is 2 excess")
    void excessDamageCountsTheDealersDeathtouch() {
        Permanent nighthawk = harness.addToBattlefieldAndReturn(player1, new VampireNighthawk());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        resolveDealtBy(nighthawk, giant.getId(),
                DealDamageEffect.toAnyTarget(new Fixed(3)).byTriggeringPermanent(),
                new ConditionalEffect(new EventValueAtLeast(2), new GainLifeEffect(5)));

        assertThat(giant.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.getLife(player1.getId())).isEqualTo(28);
    }

    @Test
    @DisplayName("Any-target damage dealt by the triggering permanent is the resolution's damage step")
    void anyTargetDamageByTheTriggeringPermanentIsTheDamageStep() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        resolveDealtBy(bears, player2.getId(),
                DealDamageEffect.toAnyTarget(new Fixed(2)).byTriggeringPermanent(),
                new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Player-or-planeswalker damage dealt by the triggering creature is the resolution's damage step")
    void playerOrPlaneswalkerDamageByTheTriggeringCreatureIsTheDamageStep() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        resolveDealtBy(bears, player2.getId(),
                DealDamageEffect.toTargetPlayerOrPlaneswalker(new Fixed(2)).byTriggeringPermanent(),
                new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Each creature of a set deals damage equal to its power to itself only, as its own source")
    void eachCreatureDealsItsPowerToItself() {
        Permanent nighthawk = harness.addToBattlefieldAndReturn(player1, new VampireNighthawk());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        resolveDealtBy(bears, null, DealDamageEffect.eachToItself(Subjects.allCreatures(), new SourcePower()),
                new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

        assertThat(nighthawk.getMarkedDamage()).isEqualTo(2);
        assertThat(giant.getMarkedDamage()).isEqualTo(3);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        // Vampire Nighthawk's lifelink (2), then the step's 7 damage.
        assertThat(gd.getLife(player1.getId())).isEqualTo(29);
    }

    @Test
    @DisplayName("Each Aura of a set deals the damage, as its own source, to the creature it's attached to only")
    void eachAuraDealsDamageToTheCreatureItsAttachedTo() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent onGiant = harness.addToBattlefieldAndReturn(player1, new BlessingOfLeeches());
        onGiant.setAttachedTo(giant.getId());
        Permanent onForest = harness.addToBattlefieldAndReturn(player2, new WildGrowth());
        onForest.setAttachedTo(forest.getId());

        resolveDealtBy(giant, null, DealDamageEffect.eachToAttachedCreature(
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentHasSubtypePredicate(CardSubtype.AURA)),
                        new Fixed(2)),
                new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

        assertThat(giant.getMarkedDamageBySource()).containsOnlyKeys(onGiant.getId()).containsEntry(onGiant.getId(), 2);
        assertThat(forest.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A set dealing damage to what it's attached to names no target")
    void eachToAttachedCreatureRefusesATarget() {
        assertThatThrownBy(() -> DealDamageEffect.eachToAttachedCreature(Subjects.target(), new Fixed(2)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A set dealing damage to itself names no target")
    void eachToItselfRefusesATarget() {
        assertThatThrownBy(() -> DealDamageEffect.eachToItself(Subjects.target(), new SourcePower()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A target permanent deals the damage to the permanent the trigger event was about")
    void targetDealsDamageToTheTriggeringPermanent() {
        Permanent nighthawk = harness.addToBattlefieldAndReturn(player1, new VampireNighthawk());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        resolveDealtBy(giant, nighthawk.getId(),
                DealDamageEffect.to(Subjects.triggering(), 2).dealtBy(Subjects.target()));

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(nighthawk.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("The attacked player is dealt the damage, which is the resolution's damage step")
    void attackedPlayerIsDealtTheDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setAttacking(true);
        bears.setAttackTarget(player2.getId());

        resolveDealtBy(bears, null,
                DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy(Subjects.triggering(), 3),
                new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        assertThat(gd.getLife(player1.getId())).isEqualTo(23);
    }

    @Test
    @DisplayName("A departed attacker's damage goes to the one it was attacking as the ability triggered")
    void departedAttackerReadsTheRecordedAttackTarget() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Attack trigger",
                List.of(DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy(Subjects.triggering(), 2)), null,
                (UUID) null);
        entry.setTriggeringPermanentId(bears.getId());
        entry.setAttackedTargetId(player2.getId());
        harness.sacrifice(bears);
        gd.stack.add(entry);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An attacker that attacks no one deals no damage to anyone")
    void attackerAttackingNoOneDealsNothing() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        resolveDealtBy(bears, null, DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy(Subjects.triggering(), 3));

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("The attacked player or planeswalker is read from the source or the triggering creature only")
    void attackedRecipientRefusesATargetSubject() {
        assertThatThrownBy(() -> DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy(Subjects.target(), 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Nested
    @DisplayName("Damage a card outside the battlefield deals")
    class DealtByCards {

        @Test
        @DisplayName("A card a step exiled deals damage equal to its power, its lifelink gaining its owner life")
        void exiledCardDealsItsPowerWithItsOwnersLifelink() {
            Card child = new ChildOfNight();
            harness.setGraveyard(player2, List.of(child));

            gd.stack.add(TestStackDoor.triggered(child, player1.getId(), "Exile it; it deals damage",
                    List.of(ExileCardsEffect.cards(Subjects.sourceCard()),
                            DealDamageEffect.to(Subjects.you(), new SourceCardPower())
                                    .dealtBy(Subjects.cardsThisWay(StepKind.EXILE)),
                            new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE))),
                    null, (UUID) null));
            harness.passBothPriorities();

            assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId).contains(child.getId());
            // 2 damage, then the step's 2 damage gained back.
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
            assertThat(gd.getLife(player2.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("With no card exiled this way, no damage is dealt")
        void noCardDealsNoDamage() {
            resolveDealtBy(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()), null,
                    DealDamageEffect.to(Subjects.you(), new SourceCardPower())
                            .dealtBy(Subjects.cardsThisWay(StepKind.EXILE)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("A card that deals damage declares no target")
        void cardDealerRefusesATarget() {
            assertThatThrownBy(() -> DealDamageEffect.to(Subjects.source(), new SourceCardPower())
                    .dealtBy(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Damage a card deals takes no rider")
        void cardDealerRefusesARider() {
            assertThatThrownBy(() -> DealDamageEffect.toAnyTarget(2).unpreventable()
                    .dealtBy(Subjects.cardsThisWay(StepKind.EXILE)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Damage divided as a player chooses among a set, as it resolves")
    class DividedAmongASet {

        /** Player 1's creatures. */
        private final PermanentSubject yourCreatures =
                Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate());

        /** "Target creature deals damage equal to its power divided as its controller chooses among [your creatures]". */
        private DealDamageEffect targetDividesItsPower() {
            return DealDamageEffect.toEach(yourCreatures, new SourcePower()).dealtBy(Subjects.target())
                    .dividedAsChosenBy(Subjects.controllerOf(Subjects.target()));
        }

        @Test
        @DisplayName("The target's controller is asked about each permanent in turn, the last one getting the rest")
        void controllerDividesAmongTheSet() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolveDealtBy(giant, giant.getId(), targetDividesItsPower(),
                    new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));
            PendingInteraction.XValueChoice division =
                    gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            harness.handleXValueChosen(player2, 1);

            assertThat(division.playerId()).isEqualTo(player2.getId());
            assertThat(division.divisionRecipientId()).isEqualTo(first.getId());
            assertThat(division.maxValue()).isEqualTo(3);
            assertThat(first.getMarkedDamage()).isEqualTo(1);
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(second);
            // The step's 3 damage, read after the division.
            assertThat(gd.getLife(player1.getId())).isEqualTo(23);
            assertThat(gd.pendingETBDamageAssignments).isEmpty();
            assertThat(gd.pendingDividedDamageTargetId).isNull();
        }

        @Test
        @DisplayName("A permanent given all of it leaves none for the rest, who aren't asked")
        void allOnOneLeavesNoneForTheRest() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent third = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolveDealtBy(giant, giant.getId(), targetDividesItsPower());
            harness.handleXValueChosen(player2, 3);

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(first).contains(second, third);
            assertThat(second.getMarkedDamage()).isZero();
            assertThat(third.getMarkedDamage()).isZero();
        }

        @Test
        @DisplayName("The only permanent of the set is dealt all of it unasked")
        void onlyPermanentGetsAllUnasked() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolveDealtBy(giant, giant.getId(), targetDividesItsPower());

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        }

        @Test
        @DisplayName("An amount of 0 deals no damage and asks nothing")
        void zeroAmountAsksNothing() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolveDealtBy(giant, giant.getId(), DealDamageEffect.toEach(yourCreatures, new Fixed(0))
                    .dealtBy(Subjects.target()).dividedAsChosenBy(Subjects.controllerOf(Subjects.target())));

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(first.getMarkedDamage()).isZero();
        }

        @Test
        @DisplayName("A division is made among the permanents of a set by one dealer only")
        void divisionRefusesOtherShapes() {
            assertThatThrownBy(() -> DealDamageEffect.toAnyTarget(3).dividedAsChosenBy(Subjects.you()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> DealDamageEffect.toEach(yourCreatures, 3).dealtBy(yourCreatures)
                    .dividedAsChosenBy(Subjects.you()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> DealDamageEffect.toEach(yourCreatures, 3).andTo(Subjects.eachPlayer())
                    .dividedAsChosenBy(Subjects.you()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
