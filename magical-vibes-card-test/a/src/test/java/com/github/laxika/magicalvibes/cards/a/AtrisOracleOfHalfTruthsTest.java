package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DevourerOfMemory;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LeylineOfSanctity;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AtrisOracleOfHalfTruths.class, Forest.class, Island.class, Plains.class, Swamp.class,
        DevourerOfMemory.class, LeylineOfSanctity.class, LeylineOfTheVoid.class})
class AtrisOracleOfHalfTruthsTest extends BaseCardTest {

    @Test
    @DisplayName("ETB asks the targeted opponent to separate the top three cards")
    void targetedOpponentSeparatesTopThree() {
        Card island = new Island();
        Card forest = new Forest();
        Card swamp = new Swamp();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(island, forest, swamp, plains));

        cast();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(
                island.getId(), forest.getId(), swamp.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(plains);
        assertThat(gd.peekPendingInteraction(PendingPileSeparation.class).targetPlayerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The controller chooses either pile for hand and puts the other into the graveyard")
    void controllerChoosesPile() {
        Card island = new Island();
        Card forest = new Forest();
        Card swamp = new Swamp();
        harness.setLibrary(player1, List.of(island, forest, swamp));

        cast();
        harness.handleMultipleCardsChosen(player2, List.of(island.getId()));

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.description().renderPublic()).contains(forest.getName(), swamp.getName())
                .doesNotContain(island.getName());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(island);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(forest, swamp);
    }

    @Test
    @DisplayName("The ETB cannot target its controller")
    void cannotTargetController() {
        harness.setHand(player1, List.of(new AtrisOracleOfHalfTruths()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, player1.getId()))
                .hasMessageContaining("opponent");
    }

    @Test
    @DisplayName("Choosing the face-up pile puts the face-down pile into the graveyard")
    void controllerCanChooseFaceUpPile() {
        Card island = new Island();
        Card forest = new Forest();
        Card swamp = new Swamp();
        harness.setLibrary(player1, List.of(island, forest, swamp));

        cast();
        harness.handleMultipleCardsChosen(player2, List.of(island.getId()));
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(forest, swamp);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(island);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Either pile may be empty, and choosing it puts all three cards into the graveyard")
    void eitherPileCanBeEmptyAndChosen(boolean faceDownEmpty) {
        Card island = new Island();
        Card forest = new Forest();
        Card swamp = new Swamp();
        List<Card> cards = List.of(island, forest, swamp);
        harness.setLibrary(player1, cards);

        cast();
        harness.handleMultipleCardsChosen(player2,
                faceDownEmpty ? List.of() : cards.stream().map(Card::getId).toList());
        harness.handleMayAbilityChosen(player1, faceDownEmpty);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrderElementsOf(cards);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    @DisplayName("A library with fewer than three cards has all of its cards separated")
    void shortLibraryUsesAllAvailableCards(int size) {
        List<Card> cards = List.<Card>of(new Island(), new Forest()).subList(0, size);
        harness.setLibrary(player1, cards);

        cast();
        harness.handleMultipleCardsChosen(player2, cards.stream().map(Card::getId).toList());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrderElementsOf(cards);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An empty library resolves without asking anyone for a pile")
    void emptyLibraryFinishesWithoutPileChoice() {
        harness.setLibrary(player1, List.of());

        cast();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({DevourerOfMemory.class})
    @DisplayName("Putting a pile of two cards into the graveyard triggers Devourer of Memory once")
    void graveyardPileTriggersDevourerOnce() {
        Permanent devourer = harness.addToBattlefieldAndReturn(player1, new DevourerOfMemory());
        Card island = new Island();
        Card forest = new Forest();
        Card swamp = new Swamp();
        harness.setLibrary(player1, List.of(island, forest, swamp));

        cast();
        harness.handleMultipleCardsChosen(player2, List.of(island.getId()));
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(forest, swamp);
        assertThat(gqs.getEffectivePower(gd, devourer)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, devourer)).isEqualTo(2);
        assertThat(gqs.hasCantBeBlocked(gd, devourer)).isTrue();
    }

    @Test
    @CardUsed({LeylineOfTheVoid.class})
    @DisplayName("Leyline of the Void exiles the pile that would go to the graveyard")
    void graveyardPileRespectsLeylineReplacement() {
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        Card island = new Island();
        Card forest = new Forest();
        Card swamp = new Swamp();
        harness.setLibrary(player1, List.of(island, forest, swamp));

        cast();
        harness.handleMultipleCardsChosen(player2, List.of(island.getId()));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(island);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(forest, swamp);
    }

    @Test
    @DisplayName("Only the targeted opponent is logged as looking at the top three cards")
    void logNamesTargetedOpponentAsLooking() {
        harness.setLibrary(player1, List.of(new Island(), new Forest(), new Swamp()));

        cast();

        String controllerName = gd.playerIdToName.get(player1.getId());
        String opponentName = gd.playerIdToName.get(player2.getId());
        assertThat(gameLogContains(controllerName + " looks at the top 3 cards")).isFalse();
        assertThat(gameLogContains(opponentName + " looks at the top 3 cards")).isTrue();
    }

    @Test
    @DisplayName("Putting the face-down pile into hand never names its cards in the log")
    void faceDownPilePutIntoHandStaysHidden() {
        Card island = new Island();
        harness.setLibrary(player1, List.of(island, new Forest(), new Swamp()));

        cast();
        harness.handleMultipleCardsChosen(player2, List.of(island.getId()));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(island);
        assertThat(gameLogContains("Island")).isFalse();
        assertThat(gameLogContains("Forest")).isTrue();
        assertThat(gameLogContains("Swamp")).isTrue();
    }

    @Test
    @CardUsed({LeylineOfSanctity.class})
    @DisplayName("Atris can be cast while the only opponent has hexproof, and its ability does nothing")
    void hexproofOpponentLeavesLibraryUntouched() {
        harness.addToBattlefield(player2, new LeylineOfSanctity());
        List<Card> library = List.of(new Island(), new Forest(), new Swamp());
        harness.setLibrary(player1, library);
        harness.castFromHand(player1, new AtrisOracleOfHalfTruths(), "{2}{U}{B}");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Atris, Oracle of Half-Truths");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    private void cast() {
        harness.setHand(player1, List.of(new AtrisOracleOfHalfTruths()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, player2.getId());
        resolveAllTriggers();
    }
}
