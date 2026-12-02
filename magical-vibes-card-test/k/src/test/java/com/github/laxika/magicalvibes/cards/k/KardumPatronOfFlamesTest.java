package com.github.laxika.magicalvibes.cards.k;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KardumPatronOfFlames.class, GrizzlyBears.class, LlanowarElves.class, Murder.class})
class KardumPatronOfFlamesTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking adds a flame counter and seeks a card of exactly that mana value, exiled face down")
    void attackAddsFlameCounterAndSeeksExactManaValueFaceDownWithSource() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        Card sought = new LlanowarElves();
        Card wrongManaValue = new Murder();
        harness.setLibrary(player1, List.of(sought, wrongManaValue));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(kardum.getCounterCount(CounterType.FLAME)).isEqualTo(1);
        assertThat(gd.getCardsExiledByPermanent(kardum.getId())).singleElement().satisfies(card ->
                assertThat(card).isSameAs(sought));
        assertThat(gd.exiledCards)
                .filteredOn(exiled -> kardum.getId().equals(exiled.sourcePermanentId()))
                .singleElement()
                .satisfies(exiled -> assertThat(exiled.faceDown()).isTrue());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(wrongManaValue);
    }

    @Test
    @DisplayName("On death the cards you own exiled with it go to your hand and are discarded at your next turn's end step")
    void deathReturnsOwnedCardsAndDiscardsThoseCardsAtNextTurnEndStep() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        Card sought = new LlanowarElves();
        Card unrelated = new GrizzlyBears();
        Card murder = new Murder();
        harness.setLibrary(player1, List.of(sought));
        harness.setHand(player1, List.of(unrelated, murder));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        assertThat(gd.getCardsExiledByPermanent(kardum.getId())).containsExactly(sought);

        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 1, kardum.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(unrelated, sought);
        gd.turnNumber++;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(unrelated);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sought);
    }

    @Test
    @DisplayName("A returned card that left the hand before the end step is not discarded (CR 603.7c)")
    void returnedCardThatLeftTheHandIsNotDiscarded() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        Card sought = new LlanowarElves();
        harness.setLibrary(player1, List.of(sought));
        harness.setHand(player1, List.of(new Murder()));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, kardum.getId());
        resolveAllTriggers();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sought);

        gd.turnNumber++;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(sought);
    }

    @Test
    @DisplayName("The cards aren't discarded at the end step of the turn Kardum died")
    void returnedCardsStayThroughTheEndStepOfThisTurn() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        Card sought = new LlanowarElves();
        harness.setLibrary(player1, List.of(sought));
        harness.setHand(player1, List.of(new Murder()));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, kardum.getId());
        resolveAllTriggers();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sought);
    }

    @Test
    @DisplayName("With a flame counter already on it, an attack seeks mana value two")
    void attackWithExistingFlameCounterSeeksManaValueTwo() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        kardum.getCounters().put(CounterType.FLAME, 1);
        Card sought = new GrizzlyBears();
        Card wrongManaValue = new LlanowarElves();
        harness.setLibrary(player1, List.of(wrongManaValue, sought));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(kardum.getCounterCount(CounterType.FLAME)).isEqualTo(2);
        assertThat(gd.getCardsExiledByPermanent(kardum.getId())).containsExactly(sought);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(wrongManaValue);
    }

    @Test
    @DisplayName("The counter is still put when no card matches")
    void attackStillAddsCounterWhenLibraryHasNoMatchingCard() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        Card nonmatching = new GrizzlyBears();
        harness.setLibrary(player1, List.of(nonmatching));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(kardum.getCounterCount(CounterType.FLAME)).isEqualTo(1);
        assertThat(gd.getCardsExiledByPermanent(kardum.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonmatching);
    }

    @Test
    @DisplayName("The seek reads the last-known flame counters when Kardum has died")
    void attackUsesLastKnownFlameCountersWhenKardumDiesBeforeResolution() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        kardum.getCounters().put(CounterType.FLAME, 1);
        Card sought = new LlanowarElves();
        harness.setLibrary(player1, List.of(sought));
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.BLACK, 3);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        harness.castAndResolveInstant(player1, 0, kardum.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(kardum);
        assertThat(gd.getCardsExiledByPermanent(kardum.getId())).containsExactly(sought);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(sought);
    }
    @Test
    @DisplayName("Doesn't name a card exiled face down as it goes to the hand (CR 406.3)")
    void doesNotNameACardPutIntoTheHandFromFaceDownExile() {
        Permanent kardum = addCreatureReady(player1, new KardumPatronOfFlames());
        Card hidden = new LlanowarElves();
        harness.inMutationScope(() -> gd.addToExile(player1.getId(), hidden, kardum.getId(), true));

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, kardum));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(hidden);
        assertThat(gameLogContains("Llanowar Elves")).isFalse();
    }

}
