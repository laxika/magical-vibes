package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.MosscoatGoriak;
import com.github.laxika.magicalvibes.cards.p.Parcelbeast;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Archipelagore.class, AlmightyBrushwagg.class, MosscoatGoriak.class, Parcelbeast.class})
class ArchipelagoreTest extends BaseCardTest {

    @Test
    @DisplayName("Mutation taps up to the number of times Archipelagore has mutated and locks those creatures")
    void mutationTapsAndLocksUpToMutationCountCreatures() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        Permanent bear = addCreatureReady(player2, new MosscoatGoriak());
        Permanent elves = addCreatureReady(player2, new AlmightyBrushwagg());

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.beginTriggerChoices();

        // "Up to one target creature" after the first mutation: one choice, which may be left empty.
        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.validIds()).contains(bear.getId(), elves.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        resolveOneTrigger();

        assertThat(bear.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bear.getId())).isEqualTo(1);
        assertThat(elves.isTapped()).isFalse();

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.beginTriggerChoices();

        // "Up to two target creatures" after the second mutation: a dynamic count, chosen together.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();

        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId(), elves.getId()));
        resolveOneTrigger();

        assertThat(elves.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, elves.getId())).isEqualTo(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bear.getId())).isEqualTo(1);

        harness.performUntapStep(player2);
        assertThat(bear.isTapped()).isTrue();
        assertThat(elves.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(bear.isTapped()).isFalse();
        assertThat(elves.isTapped()).isFalse();
    }

    private void resolveOneTrigger() {
        assertThat(gd.interaction.activeInteraction()).isNull();
        resolveAllTriggers();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The mutate ability may be put on the stack with no targets and then does nothing")
    void mutationMayChooseNoTargets() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        Permanent creature = addCreatureReady(player2, new MosscoatGoriak());

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.beginTriggerChoices();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveOneTrigger();

        assertThat(creature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isZero();
        assertThat(archipelagore.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, archipelagore.getId())).isZero();
    }

    @Test
    @DisplayName("Can target an already tapped creature you control, which stays tapped during your next untap step")
    void mutationCanLockAnAlreadyTappedCreatureYouControl() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        Permanent creature = addCreatureReady(player1, new MosscoatGoriak());
        creature.tap();

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.beginTriggerChoices();
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        resolveOneTrigger();

        harness.performUntapStep(player2);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isEqualTo(1);
        harness.performUntapStep(player1);
        assertThat(creature.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can be cast for its mutate cost of {5}{U}, merging with a creature and triggering its ability")
    void canBeCastForItsMutateCost() {
        Permanent host = addCreatureReady(player1, new MosscoatGoriak());
        Permanent creature = addCreatureReady(player2, new AlmightyBrushwagg());
        harness.setHand(player1, List.of(new Archipelagore()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TOP");
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        resolveOneTrigger();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(host);
        assertThat(host.getCard().getName()).isEqualTo("Archipelagore");
        assertThat(creature.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers with the right number of targets when other creatures mutate over and under it")
    void triggersWhenAnotherCreatureMutatesOntoIt() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        Permanent first = addCreatureReady(player2, new MosscoatGoriak());
        Permanent second = addCreatureReady(player2, new AlmightyBrushwagg());
        Permanent third = addCreatureReady(player2, new AlmightyBrushwagg());

        mutateParcelbeastOnto(archipelagore, "TOP");
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));
        resolveOneTrigger();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isFalse();
        assertThat(third.isTapped()).isFalse();

        mutateParcelbeastOnto(archipelagore, "BOTTOM");
        harness.handleMultiplePermanentsChosen(player1, List.of(second.getId(), third.getId()));
        resolveOneTrigger();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(archipelagore);
        assertThat(second.isTapped()).isTrue();
        assertThat(third.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, second.getId())).isEqualTo(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, third.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The remaining target is still tapped and locked when the other target has left the battlefield")
    void remainingTargetIsAffectedWhenAnotherLeaves() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        archipelagore.recordMutation();
        Permanent leaving = addCreatureReady(player2, new MosscoatGoriak());
        Permanent remaining = addCreatureReady(player2, new AlmightyBrushwagg());

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.beginTriggerChoices();
        harness.handleMultiplePermanentsChosen(player1, List.of(leaving.getId(), remaining.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(leaving);
        gd.playerGraveyards.get(player2.getId()).add(leaving.getCard());
        resolveOneTrigger();

        assertThat(remaining.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, remaining.getId())).isEqualTo(1);
    }

    private void mutateParcelbeastOnto(Permanent host, String position) {
        harness.setHand(player1, List.of(new Parcelbeast()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, position);
    }

    @Test
    @DisplayName("Casting it as an ordinary creature spell does not trigger its mutate ability")
    void ordinaryCreatureCastDoesNotTriggerMutationAbility() {
        Permanent creature = addCreatureReady(player2, new MosscoatGoriak());

        harness.castFromHand(player1, new Archipelagore(), "{5}{U}{U}");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Archipelagore");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(creature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isZero();
    }
}
