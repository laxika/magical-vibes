package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.cards.g.GeistOfSaintTraft;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ManaPools;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlluringSuitor.class, GrizzlyBears.class, Abrade.class, GeistOfSaintTraft.class})
class AlluringSuitorTest extends BaseCardTest {

    @Test
    @DisplayName("Transforms and adds two red mana that lasts until end of turn when exactly two creatures attack")
    void transformsAndAddsPersistentRedManaWhenExactlyTwoCreaturesAttack() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1, 2));
        resolveAllTriggers();

        assertThat(suitor.isTransformed()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
        assertThat(ManaPools.manaLasting(gd.playerManaPools.get(player1.getId()), ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(2);
    }

    @Test
    @DisplayName("Doesn't transform when three creatures attack")
    void doesNotTransformWhenMoreThanTwoCreaturesAttack() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1, 2, 3));
        resolveAllTriggers();

        assertThat(suitor.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Doesn't transform when a creature put onto the battlefield attacking joins a lone attacker")
    void creaturePutOntoBattlefieldAttackingDoesNotCountAsSecondAttacker() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new GeistOfSaintTraft());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
        });

        assertThat(countPermanents(player1, "Angel")).isEqualTo(1);
        assertThat(suitor.isTransformed()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Transforms when two creatures attack even though a third is put onto the battlefield attacking")
    void creaturePutOntoBattlefieldAttackingDoesNotStopTheTransformation() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new GeistOfSaintTraft());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1, 2));
            resolveAllTriggers();
        });

        assertThat(countPermanents(player1, "Angel")).isEqualTo(1);
        assertThat(suitor.isTransformed()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deadly Dancer doesn't transform back or add mana when exactly two creatures attack")
    void deadlyDancerDoesNotTransformBackWhenTwoCreaturesAttack() {
        Permanent dancer = addTransformedDancer(player1);
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1, 2));
        resolveAllTriggers();

        assertThat(dancer.isTransformed()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("The mana added by the transformation can pay for Deadly Dancer's ability")
    void transformManaPaysForDeadlyDancersAbility() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
            harness.activateAbility(player1, 0, null, bears.getId());
            harness.passBothPriorities();
        });

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gqs.getEffectivePower(gd, suitor)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Deadly Dancer's ability gives it and another target creature +1/+0")
    void deadlyDancerBoostsItselfAndAnotherCreature() {
        Permanent dancer = addTransformedDancer(player1);
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, other.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, dancer)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(3);
    }

    @Test
    @DisplayName("Deadly Dancer can't target itself with its ability")
    void deadlyDancerCannotTargetItself() {
        Permanent dancer = addTransformedDancer(player1);
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, dancer.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Doesn't transform when only one creature attacks")
    void doesNotTransformWhenOnlyOneCreatureAttacks() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(suitor.isTransformed()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Doesn't transform when an opponent attacks with exactly two creatures")
    void doesNotTransformWhenOpponentAttacksWithTwoCreatures() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player2, new AlluringSuitor());
        addCreatureReady(player2, new AlluringSuitor());

        declareAttackers(player2, List.of(0, 1));
        resolveAllTriggers();

        assertThat(suitor.isTransformed()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Transforms when it is one of the two attacking creatures")
    void transformsWhenSuitorIsOneOfTheTwoAttackers() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new AlluringSuitor());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(suitor.isTransformed()).isTrue();
        assertThat(suitor.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(4);
    }

    @Test
    @DisplayName("Still transforms when one of the two attackers dies before the ability resolves")
    void attackTriggerStillTransformsSuitorAfterAnAttackerDies() {
        Permanent suitor = addCreatureReady(player1, new AlluringSuitor());
        Permanent attacker = addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new AlluringSuitor());
        harness.setHand(player2, List.of(new Abrade()));
        harness.addMana(player2, ManaColor.RED, 2);

        declareAttackers(List.of(1, 2));
        harness.castInstant(player2, 0, 0, attacker.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
        resolveAllTriggers();

        assertThat(suitor.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("The added mana remains through the end step and is lost as the turn ends")
    void transformManaSurvivesUntilEndStepButExpiresAtEndOfTurn() {
        addCreatureReady(player1, new AlluringSuitor());
        addCreatureReady(player1, new AlluringSuitor());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(4);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Deadly Dancer can boost an opponent's creature, and both boosts end with the turn")
    void deadlyDancerCanBoostAnOpponentsCreatureAndBoostsExpire() {
        Permanent dancer = addTransformedDancer(player1);
        Permanent other = addCreatureReady(player2, new AlluringSuitor());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, other.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, dancer)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, dancer)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deadly Dancer gets no boost when the ability's only target dies before it resolves")
    void deadlyDancerDoesNotBoostItselfWhenItsOnlyTargetDies() {
        Permanent dancer = addTransformedDancer(player1);
        Permanent other = addCreatureReady(player2, new AlluringSuitor());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setHand(player2, List.of(new Abrade()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, other.getId());
        harness.castInstant(player2, 0, 0, other.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(other);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, dancer)).isEqualTo(3);
    }

    @Test
    @DisplayName("The target still gets +1/+0 when Deadly Dancer dies before its ability resolves")
    void deadlyDancerStillBoostsItsTargetAfterDancerDies() {
        Permanent dancer = addTransformedDancer(player1);
        Permanent other = addCreatureReady(player1, new AlluringSuitor());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setHand(player2, List.of(new Abrade()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, other.getId());
        harness.castInstant(player2, 0, 0, dancer.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(dancer);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(3);
    }

    private Permanent addTransformedDancer(Player player) {
        AlluringSuitor card = new AlluringSuitor();
        Permanent dancer = addCreatureReady(player, card);
        dancer.setCard(card.getBackFaceCard());
        dancer.setTransformed(true);
        return dancer;
    }
}
