package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.HandToLibraryPlacement;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ScrollRackEffect;
import com.github.laxika.magicalvibes.model.effect.SylvanLibraryDrawEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenCardsEffectHandlerBean;
import com.github.laxika.magicalvibes.service.effect.normalfx.OpponentsExiledCardsSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Cards chosen for a resolving step, for the library and for exile")
class ChosenCardsContinuationsTest {

    private final InteractionHandlerRegistry interactions = mock(InteractionHandlerRegistry.class);
    private final GameLogService gameLogService = mock(GameLogService.class);
    private final PermanentRemovalService permanentRemovalService = mock(PermanentRemovalService.class);

    private Player alice;
    private UUID bobId;
    private GameData gameData;
    private Card one;
    private Card two;
    private Card three;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bobId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.addAll(List.of(alice.getId(), bobId));
        gameData.orderedPlayerIds.addAll(List.of(alice.getId(), bobId));
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bobId, "Bob");
        one = card("One");
        two = card("Two");
        three = card("Three");
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private String logged() {
        ArgumentCaptor<GameLogEntry> line = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService).append(eq(gameData), line.capture());
        return line.getValue().plainText();
    }

    @Test
    @DisplayName("The handler of the effect that asked gets the resolving entry and the cards in the chosen order")
    void effectGoesOnWithTheCards() {
        ScrollRackEffect effect = new ScrollRackEffect();
        ChosenCardsEffectHandlerBean handler = mock(ChosenCardsEffectHandlerBean.class);
        doReturn(ScrollRackEffect.class).when(handler).handledEffect();
        StackEntry entry = resolving();
        when(handler.completeCards(gameData, entry, alice, effect, List.of(two, one))).thenReturn(Epilogue.NEXT_PROMPT);
        when(handler.killsBeforeChangingAnything()).thenReturn(true);
        var continuation = new ChosenCardsEffectContinuation(List.of(handler));
        var context = new CardChoiceContext.ForEffect(effect);

        assertThat(continuation.apply(gameData, alice, context, List.of(two, one))).isEqualTo(Epilogue.NEXT_PROMPT);
        assertThat(continuation.killsBeforeChangingAnything(context, List.of(two, one))).isTrue();
    }

    @Test
    @DisplayName("Cards chosen for an effect whose handler takes none are refused")
    void effectWithoutHandlerIsRefused() {
        var continuation = new ChosenCardsEffectContinuation(List.of());

        assertThatThrownBy(() -> continuation.apply(gameData, alice,
                new CardChoiceContext.ForEffect(new SylvanLibraryDrawEffect()), List.of(one)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("SylvanLibraryDrawEffect");
    }

    private StackEntry resolving() {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, one, alice.getId(), "One", List.of());
        gameData.pendingEffectResolutionEntry = entry;
        return entry;
    }

    private Epilogue putOnLibrary(HandToLibraryPlacement placement, Card... chosen) {
        return new PutOnLibraryContinuation(interactions, gameLogService)
                .apply(gameData, alice, new CardChoiceContext.PutOnLibrary(placement), List.of(chosen));
    }

    private void aliceHolds(List<Card> hand, List<Card> library) {
        gameData.playerHands.put(alice.getId(), new ArrayList<>(hand));
        gameData.playerDecks.put(alice.getId(), new ArrayList<>(library));
    }

    @Test
    @DisplayName("Cards put on top lie in the chosen order, the first chosen on top, and the log doesn't name them")
    void onTopInTheChosenOrder() {
        aliceHolds(List.of(one, two), List.of(three));

        assertThat(putOnLibrary(HandToLibraryPlacement.TOP, two, one)).isEqualTo(Epilogue.FINISH);

        assertThat(gameData.playerDecks.get(alice.getId())).containsExactly(two, one, three);
        assertThat(gameData.playerHands.get(alice.getId())).isEmpty();
        assertThat(logged()).isEqualTo("Alice puts 2 card(s) on top of their library.");
    }

    @Test
    @DisplayName("Cards put on the bottom lie under the library in the chosen order")
    void onTheBottomInTheChosenOrder() {
        aliceHolds(List.of(one, two), List.of(three));

        putOnLibrary(HandToLibraryPlacement.BOTTOM, two, one);

        assertThat(gameData.playerDecks.get(alice.getId())).containsExactly(three, two, one);
    }

    @Test
    @DisplayName("When the player also chooses the end of the library, no card moves before that answer")
    void endOfTheLibraryIsAskedFirst() {
        aliceHolds(List.of(one, two), List.of(three));

        assertThat(putOnLibrary(HandToLibraryPlacement.PLAYER_CHOICE, one)).isEqualTo(Epilogue.NEXT_PROMPT);

        ArgumentCaptor<PendingInteraction> asked = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactions).begin(eq(gameData), asked.capture());
        assertThat(asked.getValue().decidingPlayerId()).isEqualTo(alice.getId());
        assertThat(((PendingInteraction.ColorChoice) asked.getValue()).context())
                .isEqualTo(new ChoiceContext.HandCardsLibraryEndChoice(List.of(one.getId())));
        assertThat(gameData.playerHands.get(alice.getId())).containsExactly(one, two);
        assertThat(gameData.playerDecks.get(alice.getId())).containsExactly(three);
    }

    private Epilogue exile(String cardNames, List<UUID> alwaysFound, boolean shuffles, Card... chosen) {
        return new ExileFoundCardsContinuation(permanentRemovalService, gameLogService).apply(gameData, alice,
                new CardChoiceContext.ExileFoundCards(bobId, cardNames, null, new ScrollRackEffect(), alwaysFound,
                        new CardChoiceContext.ExileFoundCards.SearchedZones(
                                Set.of(Zone.HAND, Zone.GRAVEYARD, Zone.LIBRARY), 0), shuffles), List.of(chosen));
    }

    private void bobHasACardInEachZone() {
        gameData.playerHands.put(bobId, new ArrayList<>(List.of(one)));
        gameData.playerGraveyards.put(bobId, new ArrayList<>(List.of(two)));
        gameData.playerDecks.put(bobId, new ArrayList<>(List.of(three)));
    }

    @Test
    @DisplayName("The chosen cards of every zone are exiled, recorded for the step, and the follow-up resolves next")
    void chosenCardsAreExiled() {
        bobHasACardInEachZone();
        StackEntry entry = resolving();

        assertThat(exile("One", List.of(), false, one, three)).isEqualTo(Epilogue.FINISH);

        assertThat(gameData.playerHands.get(bobId)).isEmpty();
        assertThat(gameData.playerDecks.get(bobId)).isEmpty();
        assertThat(gameData.getPlayerExiledCards(bobId)).containsExactly(one, three);
        assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(one.getId(), three.getId());
        assertThat(entry.getEventValue()).isEqualTo(1);
        assertThat(entry.getEffectsToResolve()).containsExactly(new ScrollRackEffect());
        assertThat(logged()).isEqualTo("Alice exiles 2 cards named \"One\" from Bob's hand, graveyard, and library.");
    }

    @Test
    @DisplayName("Cards that have to be found are exiled although they weren't chosen")
    void alwaysFoundCardsAreExiled() {
        bobHasACardInEachZone();

        exile("Two", List.of(two.getId()), true);

        assertThat(gameData.getPlayerExiledCards(bobId)).containsExactly(two);
        assertThat(gameData.playerHands.get(bobId)).containsExactly(one);
        assertThat(logged()).endsWith("Bob shuffles their library.");
    }

    @Test
    @DisplayName("A choice that isn't a search for names logs the exiled cards")
    void exiledCardsAreNamedWithoutASearch() {
        bobHasACardInEachZone();

        exile(null, List.of(), false, one);

        assertThat(logged()).isEqualTo("Alice exiles One from Bob's hand, graveyard, and library.");
    }

    @Test
    @DisplayName("Of a face-down pile an opponent owns, only as many cards are offered as may be chosen")
    void faceDownPilesAreOfferedByCount() {
        UUID sourceId = UUID.randomUUID();
        List.of(one, two, three).forEach(card -> gameData.addToExile(bobId, card, sourceId, true));

        assertThat(OpponentsExiledCardsSupport.offer(gameData, alice.getId(), 1)).containsExactly(one);
        assertThat(OpponentsExiledCardsSupport.offer(gameData, alice.getId(), 2)).containsExactly(one, two);
        assertThat(OpponentsExiledCardsSupport.offer(gameData, bobId, 2)).isEmpty();
    }

    @Test
    @DisplayName("Picked exiled cards go to their owner's graveyard")
    void pickedExiledCardsGoToTheirOwnersGraveyard() {
        GraveyardService graveyardService = mock(GraveyardService.class);
        gameData.addToExile(bobId, two);

        new OpponentsExiledCardsSupport(graveyardService, gameLogService)
                .putIntoGraveyards(gameData, alice, List.of(two.getId()));

        verify(graveyardService).addCardToGraveyard(gameData, bobId, two, Zone.EXILE);
        assertThat(gameData.findExiledCard(two.getId())).isNull();
        assertThat(logged()).isEqualTo("Alice puts Two from exile into its owner's graveyard.");
    }
}
