package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.MosscoatGoriak;
import com.github.laxika.magicalvibes.cards.p.Parcelbeast;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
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
        harness.inMutationScope(() -> harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));

        // "Up to one target creature" after the first mutation: one choice, declined by choosing yourself.
        PendingInteraction.PermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.validPermanentIds()).contains(bear.getId(), elves.getId());

        harness.handlePermanentChosen(player1, bear.getId());
        resolveOneTrigger();

        assertThat(bear.isTapped()).isTrue();
        assertThat(gd.nextUntapStepsSkipped(bear.getId())).isEqualTo(1);
        assertThat(elves.isTapped()).isFalse();

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.inMutationScope(() -> harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));

        // "Up to two target creatures" after the second mutation: a dynamic count, chosen one target at a time.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();

        harness.handlePermanentChosen(player1, bear.getId());
        harness.handlePermanentChosen(player1, elves.getId());
        resolveOneTrigger();

        assertThat(elves.isTapped()).isTrue();
        assertThat(gd.nextUntapStepsSkipped(elves.getId())).isEqualTo(1);
        assertThat(gd.nextUntapStepsSkipped(bear.getId())).isEqualTo(1);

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
        harness.inMutationScope(() -> harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));
        harness.handlePermanentChosen(player1, player1.getId());
        resolveOneTrigger();

        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.nextUntapStepsSkipped(creature.getId())).isZero();
        assertThat(archipelagore.isTapped()).isFalse();
        assertThat(gd.nextUntapStepsSkipped(archipelagore.getId())).isZero();
    }

    @Test
    @DisplayName("Can target an already tapped creature you control, which stays tapped during your next untap step")
    void mutationCanLockAnAlreadyTappedCreatureYouControl() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        Permanent creature = addCreatureReady(player1, new MosscoatGoriak());
        creature.tap();

        harness.inMutationScope(() -> ActionEvents.mutated(
                gd, archipelagore, List.of(archipelagore.getCard()), player1.getId()));
        harness.inMutationScope(() -> harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));
        harness.handlePermanentChosen(player1, creature.getId());
        resolveOneTrigger();

        harness.performUntapStep(player2);
        assertThat(gd.nextUntapStepsSkipped(creature.getId())).isEqualTo(1);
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
        harness.handlePermanentChosen(player1, creature.getId());
        resolveOneTrigger();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(host);
        assertThat(host.getCard().getName()).isEqualTo("Archipelagore");
        assertThat(creature.isTapped()).isTrue();
        assertThat(gd.nextUntapStepsSkipped(creature.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers with the right number of targets when other creatures mutate over and under it")
    void triggersWhenAnotherCreatureMutatesOntoIt() {
        Permanent archipelagore = addCreatureReady(player1, new Archipelagore());
        Permanent first = addCreatureReady(player2, new MosscoatGoriak());
        Permanent second = addCreatureReady(player2, new AlmightyBrushwagg());
        Permanent third = addCreatureReady(player2, new AlmightyBrushwagg());

        mutateParcelbeastOnto(archipelagore, "TOP");
        harness.handlePermanentChosen(player1, first.getId());
        resolveOneTrigger();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isFalse();
        assertThat(third.isTapped()).isFalse();

        mutateParcelbeastOnto(archipelagore, "BOTTOM");
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, third.getId());
        resolveOneTrigger();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(archipelagore);
        assertThat(second.isTapped()).isTrue();
        assertThat(third.isTapped()).isTrue();
        assertThat(gd.nextUntapStepsSkipped(second.getId())).isEqualTo(1);
        assertThat(gd.nextUntapStepsSkipped(third.getId())).isEqualTo(1);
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
        harness.inMutationScope(() -> harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));
        harness.handlePermanentChosen(player1, leaving.getId());
        harness.handlePermanentChosen(player1, remaining.getId());
        gd.playerBattlefields.get(player2.getId()).remove(leaving);
        gd.playerGraveyards.get(player2.getId()).add(leaving.getCard());
        resolveOneTrigger();

        assertThat(remaining.isTapped()).isTrue();
        assertThat(gd.nextUntapStepsSkipped(remaining.getId())).isEqualTo(1);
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
        assertThat(gd.nextUntapStepsSkipped(creature.getId())).isZero();
    }
}
