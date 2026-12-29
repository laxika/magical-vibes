package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Asking for a triggered ability's modes, chooser and target as it goes on the stack")
@CardUsed(GrizzlyBears.class)
class TriggerChoiceServiceTest extends BaseCardTest {

    private static final ChooseOneEffect.ChooseOneOption GAIN =
            new ChooseOneEffect.ChooseOneOption("Gain", new GainLifeEffect(1));
    private static final ChooseOneEffect.ChooseOneOption DRAW =
            new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1));
    private static final ChooseOneEffect.ChooseOneOption DESTROY =
            new ChooseOneEffect.ChooseOneOption("Destroy", new DestroyTargetPermanentEffect());

    private TriggerChoiceService service;

    @BeforeEach
    void findService() {
        service = GameTestEngineContext.get().getBean(TriggerChoiceService.class);
    }

    private StackEntry parked(CardEffect... effects) {
        Card source = new Card();
        source.setName("Test Source");
        StackEntry entry = TestStackDoor.triggered(source, player1.getId(), "Test trigger", List.of(effects));
        entry.setParkedAtStackDoor(true);
        return entry;
    }

    private StackEntry parkedModal(ChooseOneEffect modal) {
        StackEntry entry = parked(modal);
        entry.setProgress(TriggerChoices.ofModal(modal));
        return entry;
    }

    private void ask(StackEntry trigger) {
        gd.queueInteraction(new PermanentChoiceContext.TriggerTargetChoice(trigger));
        harness.inMutationScope(() -> service.askNext(gd));
    }

    private List<String> offeredModes() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options();
    }

    @Test
    @DisplayName("Only modes with a legal target are offered (CR 700.2b)")
    void offersLegalModes() {
        ask(parkedModal(new ChooseOneEffect(List.of(GAIN, DESTROY))));

        assertThat(offeredModes()).containsExactly("Gain");
    }

    @Test
    @DisplayName("An ability none of whose modes is legal is removed")
    void noLegalModeRemovesTheAbility() {
        ask(parkedModal(new ChooseOneEffect(List.of(DESTROY))));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingInteractions).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An ability that must choose more modes than are legal is removed")
    void tooFewLegalModesRemoveTheAbility() {
        ask(parkedModal(new ChooseOneEffect(List.of(GAIN, DESTROY), 2)));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("\"Choose one that hasn't been chosen\" doesn't offer a mode its source chose before, and records the new one")
    void remembersChosenModes() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        source.getChosenModeLabels().add("Gain");
        ChooseOneEffect modal = ChooseOneEffect.notYetChosen(List.of(GAIN, DRAW));
        StackEntry trigger = TestStackDoor.triggered(source.getCard(), player1.getId(), "Test trigger", List.of(modal),
                0, source.getId());
        trigger.setParkedAtStackDoor(true);
        trigger.setProgress(TriggerChoices.ofModal(modal));

        ask(trigger);
        assertThat(offeredModes()).containsExactly("Draw");
        harness.handleListChoice(player1, "Draw");

        assertThat(source.getChosenModeLabels()).containsExactlyInAnyOrder("Gain", "Draw");
        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getEffectsToResolve()).containsExactly(new DrawCardEffect(1)));
    }

    @Test
    @DisplayName("Modes picked one after the other go on the stack in printed order (CR 608.2c)")
    void modesGoOnTheStackInPrintedOrder() {
        ask(parkedModal(new ChooseOneEffect(List.of(GAIN, DRAW, DESTROY), false, 1, 3)));
        harness.handleListChoice(player1, "Draw");
        assertThat(offeredModes()).containsExactly("Gain", ChooseOneEffect.FINISH_MODE_SELECTION);
        harness.handleListChoice(player1, "Gain");
        harness.handleListChoice(player1, ChooseOneEffect.FINISH_MODE_SELECTION);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getEffectsToResolve()).containsExactly(new GainLifeEffect(1), new DrawCardEffect(1));
            assertThat(entry.progress(TriggerChoices.class)).isNull();
        });
    }

    @Test
    @DisplayName("A chosen mode's target is asked next, and the parked ability is the same one throughout")
    void modeThenTarget() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        StackEntry trigger = parkedModal(new ChooseOneEffect(List.of(GAIN, DESTROY)));

        ask(trigger);
        assertThat(((ChoiceContext.TriggeredModalChoice) gd.interaction.activeInteraction(
                PendingInteraction.ColorChoice.class).context()).triggerRecord()).isSameAs(trigger);
        harness.handleListChoice(player1, "Destroy");

        assertThat(((PermanentChoiceContext.TriggerTargetChoice) gd.interaction.permanentChoiceContext())
                .triggerRecord()).isSameAs(trigger);
        harness.handlePermanentChosen(player1, bears.getId());
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("With one opponent, a target of an opponent's choice is asked of them at once")
    void loneOpponentChoosesTheTarget() {
        StackEntry trigger = parked(DealDamageEffect.toAnyTargetOfAnOpponentsChoice(1));

        ask(trigger);
        assertThat(TriggerChoices.of(trigger).chooserId()).isEqualTo(player2.getId());
        assertThat(TriggerTargetLegality.targetChooser(gd, trigger)).isEqualTo(player2.getId());
        harness.inMutationScope(() -> service.askNext(gd));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("A mandatory target with none legal removes the ability; \"up to one\" goes on the stack without a target")
    void noLegalTarget() {
        ask(parked(new DestroyTargetPermanentEffect()));
        assertThat(gd.stack).isEmpty();

        ask(parked(PutCountersEffect.upToOneTarget(
                CounterType.PLUS_ONE_PLUS_ONE,
                new Fixed(1))));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getTargetId()).isNull());
    }

    @Test
    @DisplayName("A copy of the game answers its own copy of a parked ability")
    void simulationCopyHasItsOwnChoices() {
        StackEntry trigger = parkedModal(new ChooseOneEffect(List.of(GAIN, DRAW), false, 1, 2));
        ask(trigger);

        GameData copy = gd.simulationCopy();
        StackEntry copied = ((ChoiceContext.TriggeredModalChoice) copy.interaction.activeInteraction(
                PendingInteraction.ColorChoice.class).context()).triggerRecord();

        assertThat(copied).isNotSameAs(trigger);
        copied.setProgress(TriggerChoices.of(copied).withMode(GAIN));
        assertThat(TriggerChoices.of(trigger).chosenModes()).isEmpty();
    }

    @Test
    @DisplayName("Each time an ability triggers has its modes chosen on its own (CR 603.2d)")
    void additionalTimesChooseTheirOwnModes() {
        StackEntry trigger = parkedModal(new ChooseOneEffect(List.of(GAIN, DRAW)));
        int previous = gd.beginTriggeredAbilityCopies(2);
        gd.queueInteraction(new PermanentChoiceContext.TriggerTargetChoice(trigger));
        gd.restoreTriggeredAbilityCopies(previous);

        harness.inMutationScope(() -> service.askNext(gd));
        harness.handleListChoice(player1, "Draw");
        assertThat(offeredModes()).containsExactly("Gain", "Draw");
        harness.handleListChoice(player1, "Gain");

        assertThat(gd.stack).extracting(StackEntry::getEffectsToResolve)
                .containsExactly(List.of(new DrawCardEffect(1)), List.of(new GainLifeEffect(1)));
    }

    @Test
    @DisplayName("Two targets of one group are chosen together")
    void upToTwoTargetsAreChosenTogether() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        DestroyTargetPermanentEffect destroy = new DestroyTargetPermanentEffect();
        Card source = new Card();
        source.setName("Test Source");
        source.registerEffectTargetIndex(destroy, source.target(null, 2, 2).getIndex());
        StackEntry trigger = TestStackDoor.triggered(source, player1.getId(), "Test trigger", List.of(destroy));
        trigger.setParkedAtStackDoor(true);

        ask(trigger);

        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(((MultiPermanentChoiceContext.TriggerTargets) choice.context()).minTargets()).isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player1, List.copyOf(choice.validIds()));
        assertThat(gd.stack.getLast().getTargetIds()).containsExactlyElementsOf(choice.validIds());
    }

    /** "Destroy up to one target permanent {@code first}, then target permanent {@code second}", waiting for its targets. */
    private StackEntry upToOneThenOne(CardEffect first, CardEffect second) {
        Card source = new Card();
        source.setName("Test Source");
        source.target(TargetFilters.creatureYouControl(), 0, 1).bindEffect(first);
        source.target(TargetFilters.creatureAnOpponentControls()).bindEffect(second);
        StackEntry trigger = TestStackDoor.triggered(source, player1.getId(), "Test trigger", List.of(first, second));
        trigger.setParkedAtStackDoor(true);
        return trigger;
    }

    @Test
    @DisplayName("An ability whose later instruction has no legal target is removed without asking for the first")
    void laterInstructionWithoutTargetsRemovesTheAbility() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        ask(upToOneThenOne(new DestroyTargetPermanentEffect(), new DestroyTargetPermanentEffect()));

        // The first instruction offers no target either, as none would leave the second one legal.
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingInteractions).isEmpty();
    }

    @Test
    @DisplayName("Each instruction's targets are asked in turn and kept apart on the stack")
    void instructionsAreAskedInTurn() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        CardEffect first = new DestroyTargetPermanentEffect();
        CardEffect second = new DestroyTargetPermanentEffect();

        ask(upToOneThenOne(first, second));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(gd.stack).isEmpty();
        harness.handlePermanentChosen(player1, theirs.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getTargetIds()).containsExactly(theirs.getId());
            assertThat(entry.getTargetGroupSizes()).containsExactly(0, 1);
            assertThat(entry.progress(TriggerChoices.class)).isNull();
        });
    }

    @Test
    @DisplayName("Each time an ability triggers has the targets of its instructions chosen on its own (CR 603.2d)")
    void additionalTimesChooseTheirOwnTargets() {
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent others = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int previous = gd.beginTriggeredAbilityCopies(2);
        gd.queueInteraction(new PermanentChoiceContext.TriggerTargetChoice(
                upToOneThenOne(new DestroyTargetPermanentEffect(), new DestroyTargetPermanentEffect())));
        gd.restoreTriggeredAbilityCopies(previous);

        harness.inMutationScope(() -> service.askNext(gd));
        harness.handleMultiplePermanentsChosen(player1, List.of(mine.getId()));
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handlePermanentChosen(player1, others.getId());

        assertThat(gd.stack).extracting(StackEntry::getTargetIds)
                .containsExactly(List.of(mine.getId(), bears.getId()), List.of(others.getId()));
    }

    @Test
    @DisplayName("Divided damage goes on the stack once its division among the chosen targets is announced (CR 601.2d)")
    void divisionIsAnnouncedAfterTheTargets() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        DealDividedDamageEffect divided = DealDividedDamageEffect.chosenAmongAnyTargetsAtResolution(new Fixed(3));
        Card source = new Card();
        source.setName("Test Source");
        source.target(null, 1, 99).bindEffect(divided);
        StackEntry trigger = TestStackDoor.triggered(source, player1.getId(), "Test trigger", List.of(divided));
        trigger.setParkedAtStackDoor(true);

        ask(trigger);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), player2.getId()));
        assertThat(gd.stack).isEmpty();
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "2");

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getTargetIds()).containsExactly(bears.getId(), player2.getId());
            assertThat(entry.getDamageAssignments()).containsEntry(bears.getId(), 1).containsEntry(player2.getId(), 2);
        });
    }

    private static CardEffect returnTargetCard() {
        return ReturnCardFromGraveyardEffect.builder().destination(GraveyardChoiceDestination.HAND)
                .targetGraveyard(true).build();
    }

    @Test
    @DisplayName("Target cards in a graveyard are asked for among those cards, with the parked ability itself")
    void graveyardCardsAreAskedFor() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second));
        StackEntry trigger = parked(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)));

        ask(trigger);

        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.triggerRecord()).isSameAs(trigger);
        assertThat(choice.cards()).containsExactly(first, second);
        assertThat(choice.minCount()).isZero();
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.prompt().renderPublic()).isEqualTo(
                "Test Source's ability - Choose up to 2 target cards from your graveyard.");
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getTargetCardIds()).containsExactly(second.getId());
            assertThat(entry.getTargetId()).isNull();
        });
    }

    @Test
    @DisplayName("A required target card must be chosen, and without one the ability is removed")
    void requiredGraveyardCard() {
        ask(parked(returnTargetCard()));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();

        Card card = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(card));
        ask(parked(returnTargetCard()));

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(card.getId()));
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetCardIds()).containsExactly(card.getId()));
    }

    @Test
    @DisplayName("A card in a graveyard chosen at random is a target without anyone being asked")
    void randomGraveyardCard() {
        Card card = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(card));

        ask(parked(ExileCardsEffect.cards(Subjects.targetCard(null,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)).chosenAtRandom()));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetCardIds()).containsExactly(card.getId()));
    }

    @Test
    @DisplayName("A creature and a card in a graveyard, targets of two instructions, are asked for in turn")
    void permanentThenGraveyardCard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card card = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(card));
        CardEffect destroy = new DestroyTargetPermanentEffect();
        CardEffect returning = returnTargetCard();
        Card source = new Card();
        source.setName("Test Source");
        source.target(TargetFilters.creatureAnOpponentControls()).bindEffect(destroy);
        source.target(null).bindEffect(returning);
        StackEntry trigger = TestStackDoor.triggered(source, player1.getId(), "Test trigger",
                List.of(destroy, returning));
        trigger.setParkedAtStackDoor(true);

        ask(trigger);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handleMultipleCardsChosen(player1, List.of(card.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
    }
}
