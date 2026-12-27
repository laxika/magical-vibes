package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.r.ReturnTheFavor;
import com.github.laxika.magicalvibes.cards.b.BloomHulk;
import com.github.laxika.magicalvibes.cards.c.Cankerbloom;
import com.github.laxika.magicalvibes.cards.c.ContagionClasp;
import com.github.laxika.magicalvibes.cards.c.ContagionEngine;
import com.github.laxika.magicalvibes.cards.c.ContentiousPlan;
import com.github.laxika.magicalvibes.cards.e.EvolutionSage;
import com.github.laxika.magicalvibes.cards.f.FluxChanneler;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InexorableTide;
import com.github.laxika.magicalvibes.cards.m.MerfolkSkydiver;
import com.github.laxika.magicalvibes.cards.p.PollenbrightDruid;
import com.github.laxika.magicalvibes.cards.r.RoaleskApexHybrid;
import com.github.laxika.magicalvibes.cards.s.SmellFear;
import com.github.laxika.magicalvibes.cards.s.SteadyProgress;
import com.github.laxika.magicalvibes.cards.s.SwordOfTruthAndJustice;
import com.github.laxika.magicalvibes.cards.t.TezzeretsGambit;
import com.github.laxika.magicalvibes.cards.t.Thrummingbird;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ContagionDispenser.class, BloomHulk.class, Cankerbloom.class,
        ContagionClasp.class, ContagionEngine.class, ContentiousPlan.class,
        EvolutionSage.class, FluxChanneler.class, InexorableTide.class,
        MerfolkSkydiver.class, PollenbrightDruid.class, RoaleskApexHybrid.class,
        SmellFear.class, SwordOfTruthAndJustice.class, TezzeretsGambit.class,
        Thrummingbird.class, SteadyProgress.class, GrizzlyBears.class,
        ReturnTheFavor.class})
class ContagionDispenserTest extends BaseCardTest {

    private static final Set<String> SPELLBOOK = Set.of(
            "Bloom Hulk", "Cankerbloom", "Contagion Clasp", "Contagion Engine",
            "Contentious Plan", "Evolution Sage", "Flux Channeler", "Inexorable Tide",
            "Merfolk Skydiver", "Pollenbright Druid", "Roalesk, Apex Hybrid", "Smell Fear",
            "Sword of Truth and Justice", "Tezzeret's Gambit", "Thrummingbird");

    @Test
    void entersAndOffersThreeCardsFromItsSpellbook() {
        harness.setHand(player1, List.of(new ContagionDispenser()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).hasSize(3);
        assertThat(choice.cards()).extracting(Card::getName).allMatch(SPELLBOOK::contains);

        Card drafted = choice.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, List.of(drafted.getId()));
        assertThat(gd.playerHands.get(player1.getId())).contains(drafted);
    }

    @Test
    void draftsOnlyOncePerTurnAfterProliferatingDuringItsControllersTurn() {
        harness.addToBattlefield(player1, new ContagionDispenser());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new SteadyProgress(), new SteadyProgress()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        resolveAllTriggers();
        PendingInteraction.CardPick firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(firstChoice).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(firstChoice.cards().getFirst().getId()));
        resolveAllTriggers();

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class))
                .isNull();
    }

    @Test
    void doesNotDraftWhenTheControllerProliferatesOnAnotherPlayersTurn() {
        harness.addToBattlefield(player1, new ContagionDispenser());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new SteadyProgress()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class))
                .isNull();
    }

    @Test
    void enteringProliferatesExistingCountersAndEachDispenserDrafts() {
        Permanent dispenser = harness.addToBattlefieldAndReturn(player1, new ContagionDispenser());
        dispenser.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of(new ContagionDispenser()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(dispenser.getId()));
        resolveAllTriggers();

        assertThat(dispenser.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
        PendingInteraction.CardPick firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(firstChoice).isNotNull();
        Card firstDraft = firstChoice.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, List.of(firstDraft.getId()));
        resolveAllTriggers();
        PendingInteraction.CardPick secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(secondChoice).isNotNull();
        Card secondDraft = secondChoice.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, List.of(secondDraft.getId()));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(firstDraft, secondDraft);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class))
                .isNull();
    }

    @Test
    void draftsEvenWhenNoEligiblePermanentIsChosen() {
        Permanent dispenser = harness.addToBattlefieldAndReturn(player1, new ContagionDispenser());
        dispenser.setCounterCount(CounterType.CHARGE, 1);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new SteadyProgress()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(dispenser.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class))
                .isNotNull();
    }

    @Test
    void doesNotDraftWhenAnOpponentProliferatesDuringTheControllersTurn() {
        harness.addToBattlefield(player1, new ContagionDispenser());
        harness.setHand(player1, List.of());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new SteadyProgress()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveInstant(player2, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class))
                .isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An opponent's copy of the proliferate trigger lets that opponent draft a card")
    void opponentsCopyDraftsForThem() {
        harness.addToBattlefield(player1, new ContagionDispenser());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new SteadyProgress()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        assertThat(gd.stack).hasSize(1);

        copyTopAbilityAndStartResolvingCopy();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        Card drafted = choice.cards().getFirst();
        harness.handleMultipleCardsChosen(player2, List.of(drafted.getId()));
        assertThat(gd.playerHands.get(player2.getId())).contains(drafted);
    }

    /** The opponent copies the ability on top of the stack, and the copy starts to resolve. */
    private void copyTopAbilityAndStartResolvingCopy() {
        harness.setHand(player2, List.of(new ReturnTheFavor()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castModalInstantWithModes(player2, 0, 1, 2, new int[]{0},
                List.of(gd.stack.getLast().getTargetableId()));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
    }
}
