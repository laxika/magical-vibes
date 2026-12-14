package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsDistributeEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.interaction.LookedAtCardsDistributionInteractionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class LookAtTopCardsDistributeEffectHandlerTest {

    private static final LookAtTopCardsDistributeEffect HAND_TOP_BOTTOM = LookAtTopCardsDistributeEffect.oneEach(
            LookDestination.HAND, LookDestination.TOP_OF_LIBRARY, LookDestination.BOTTOM_OF_LIBRARY);
    private static final LookAtTopCardsDistributeEffect HAND_BOTTOM_EXILE = LookAtTopCardsDistributeEffect.oneEach(
            LookDestination.HAND, LookDestination.BOTTOM_OF_LIBRARY, LookDestination.EXILE);

    @Mock
    private GameLogService gameLogService;
    @Mock
    private SessionManager sessionManager;
    @Mock
    private CardViewFactory cardViewFactory;
    private GameData gd;
    private UUID player1Id;
    private LookAtTopCardsDistributeEffectHandler handler;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.playerIds.add(player1Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.activePlayerId = player1Id;

        LibraryRevealSupport libraryRevealSupport = new LibraryRevealSupport(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService));
        InteractionHandlerRegistry interactionHandlerRegistry = new InteractionHandlerRegistry(
                () -> mock(com.github.laxika.magicalvibes.service.event.GameMutationCoordinator.class));
        LookedAtCardsDistributionInteractionHandler distributionHandler = new LookedAtCardsDistributionInteractionHandler(
                gameLogService, mock(ExileService.class), mock(InputCompletionService.class));
        interactionHandlerRegistry.register(distributionHandler);
        handler = new LookAtTopCardsDistributeEffectHandler(gameLogService, interactionHandlerRegistry,
                libraryRevealSupport, distributionHandler);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private StackEntry spell(LookAtTopCardsDistributeEffect effect) {
        return new StackEntry(StackEntryType.INSTANT_SPELL, card("Spell"), player1Id, "Spell", List.of(effect));
    }

    @Test
    @DisplayName("An empty library asks nothing and logs it")
    void emptyLibraryDoesNothing() {
        handler.resolve(gd, spell(HAND_TOP_BOTTOM), HAND_TOP_BOTTOM);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("library is empty")));
    }

    @Test
    @DisplayName("A single library card goes to the first destination unasked")
    void singleCardGoesToFirstDestination() {
        Card only = card("Grizzly Bears");
        gd.playerDecks.get(player1Id).add(only);

        handler.resolve(gd, spell(HAND_TOP_BOTTOM), HAND_TOP_BOTTOM);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1Id)).containsExactly(only);
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
    }

    @Test
    @DisplayName("Three library cards are offered with all three destinations, privately")
    void threeCardsAskWithEveryDestination() {
        gd.playerDecks.get(player1Id).addAll(List.of(card("A"), card("B"), card("C"), card("D")));

        handler.resolve(gd, spell(HAND_TOP_BOTTOM), HAND_TOP_BOTTOM);

        var choice = gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class);
        assertThat(choice.playerId()).isEqualTo(player1Id);
        assertThat(choice.cards()).extracting(Card::getName).containsExactly("A", "B", "C");
        assertThat(choice.destinations()).containsExactly(
                LookDestination.HAND, LookDestination.TOP_OF_LIBRARY, LookDestination.BOTTOM_OF_LIBRARY);
        verifyNoInteractions(sessionManager);
    }

    @Test
    @DisplayName("Two library cards are offered only the first two destinations")
    void twoCardsAskWithTheFirstTwoDestinations() {
        gd.playerDecks.get(player1Id).addAll(List.of(card("A"), card("B")));

        handler.resolve(gd, spell(HAND_BOTTOM_EXILE), HAND_BOTTOM_EXILE);

        var choice = gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class);
        assertThat(choice.destinations()).containsExactly(LookDestination.HAND, LookDestination.BOTTOM_OF_LIBRARY);
    }

    @Test
    @DisplayName("An exile destination begins the resolution's exile step as nothing, replacing an earlier one")
    void exileDestinationBeginsExileStep() {
        gd.playerDecks.get(player1Id).addAll(List.of(card("A"), card("B"), card("C")));
        StackEntry entry = spell(HAND_BOTTOM_EXILE);
        entry.recordStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of(player1Id)));

        handler.resolve(gd, entry, HAND_BOTTOM_EXILE);

        assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).isEmpty();
    }
}
