package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MineshaftSpider;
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

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnotherChance.class, AttunedHunter.class, Forest.class, MineshaftSpider.class})
class AnotherChanceTest extends BaseCardTest {

    @Test
    @DisplayName("Mills two cards when accepted, then returns two creature cards")
    void acceptingMayMillsThenReturnsUpToTwoCreatures() {
        harness.setGraveyard(player1, List.of(new MineshaftSpider(), new MineshaftSpider(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Mineshaft Spider", "Mineshaft Spider");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Forest", "Forest", "Another Chance");
    }

    @Test
    @DisplayName("Declining the mill still returns two creature cards")
    void decliningMayStillReturnsUpToTwoCreatures() {
        harness.setGraveyard(player1, List.of(new MineshaftSpider(), new MineshaftSpider(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Mineshaft Spider", "Mineshaft Spider");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Another Chance");
    }

    @Test
    @DisplayName("Returns at most two creature cards from the graveyard")
    void returnsOnlyTwoMatchingCreatureCards() {
        harness.setGraveyard(player1, List.of(
                new MineshaftSpider(), new MineshaftSpider(), new MineshaftSpider(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Mineshaft Spider", "Mineshaft Spider");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Mineshaft Spider", "Forest", "Another Chance");
    }

    @Test
    @DisplayName("Can return both creature cards it just milled")
    void canReturnBothNewlyMilledCreatures() {
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(new MineshaftSpider(), new MineshaftSpider(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Mineshaft Spider", "Mineshaft Spider");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Another Chance");
    }

    @Test
    @DisplayName("Can return no creature cards after milling")
    void canReturnZeroCreaturesAfterMilling() {
        harness.setGraveyard(player1, List.of(new MineshaftSpider(), new MineshaftSpider()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Mineshaft Spider", "Mineshaft Spider", "Forest", "Forest", "Another Chance");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Can stop after returning one creature card")
    void canStopAfterReturningOneCreature() {
        harness.setGraveyard(player1, List.of(new MineshaftSpider(), new MineshaftSpider()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Mineshaft Spider");
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Mineshaft Spider", "Another Chance");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("With one card in library, offers no mill prompt, mills nothing and still resolves the return (CR 701.17b)")
    void oneCardLibraryOffersNoMillPrompt() {
        Card creature = new MineshaftSpider();
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(creature));
        castAnotherChanceWithoutPromptCheck();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Another Chance");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Resolves without returning noncreature cards or an opponent's creature cards")
    void resolvesWithoutReturningNoncreaturesOrOpponentsCreatures() {
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(new MineshaftSpider()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Forest", "Forest", "Another Chance");
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Mineshaft Spider");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Two returned cards leave the graveyard as one event, so a \"one or more cards\" ability triggers once (CR 603.2c)")
    void returnedCardsLeaveGraveyardTogether() {
        Permanent hunter = harness.addToBattlefieldAndReturn(player1, new AttunedHunter());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setGraveyard(player1, List.of(new MineshaftSpider(), new MineshaftSpider()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAnotherChance();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void castAnotherChance() {
        castAnotherChanceWithoutPromptCheck();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    private void castAnotherChanceWithoutPromptCheck() {
        harness.setHand(player1, List.of(new AnotherChance()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0);
    }
}
