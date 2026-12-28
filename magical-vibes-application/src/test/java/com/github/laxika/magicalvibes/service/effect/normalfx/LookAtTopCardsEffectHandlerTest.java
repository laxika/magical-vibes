package com.github.laxika.magicalvibes.service.effect.normalfx;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link LookAtTopCardsEffectHandler}, the collapsed "look at top N, choose some"
 * family (formerly the ChooseOne / ChooseN / PerChargeCounter / MayRevealByPredicate /
 * PutMatchingOnBattlefield / PutOneOnTop records). Nested by flow.
 */
@ExtendWith(MockitoExtension.class)
class LookAtTopCardsEffectHandlerTest {

    @Mock private GameLogService gameLogService;
    @Mock private SessionManager sessionManager;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private GameQueryService gameQueryService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private CardRevealService cardRevealService;

    private LibraryRevealSupport libraryRevealSupport;
    private LookAtTopCardsEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.activePlayerId = player1Id;

        // Fixed amounts resolve to their literal value; anything else (unused here) resolves to 0.
        lenient().when(amountEvaluationService.evaluate(any(), any(), any())).thenAnswer(inv -> {
            DynamicAmount a = inv.getArgument(1);
            return a instanceof Fixed f ? f.value() : 0;
        });

        libraryRevealSupport = new LibraryRevealSupport(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService));
        InteractionHandlerRegistry interactionHandlerRegistry =
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService);
        com.github.laxika.magicalvibes.service.effect.SubjectResolutionService subjectResolutionService =
                mock(com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.class);
        lenient().when(subjectResolutionService.bindCardSubjects(any(), any(), any(),
                        any(com.github.laxika.magicalvibes.model.filter.CardPredicate.class)))
                .thenAnswer(inv -> inv.getArgument(3));
        handler = new LookAtTopCardsEffectHandler(gameLogService, libraryRevealSupport, gameQueryService,
                amountEvaluationService, interactionHandlerRegistry,
                subjectResolutionService, cardRevealService);
    }

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private StackEntry entryFor(String cardName, LookAtTopCardsEffect effect) {
        return new StackEntry(StackEntryType.INSTANT_SPELL, createCard(cardName), player1Id, cardName, List.of(effect));
    }

    @Test
    @DisplayName("An empty library is logged, and nothing follows the look")
    void emptyLibraryLogs() {
        LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
        StackEntry entry = entryFor("Stress Dream", effect);

        handler.resolve(gd, entry, effect);

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("library is empty")));
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
    }

    @Test
    @DisplayName("A look at no cards does nothing")
    void zeroLookCountDoesNothing() {
        gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
        LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(0));
        StackEntry entry = entryFor("Shrine of Piercing Vision", effect);

        handler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1Id)).hasSize(1);
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
    }

    @Test
    @DisplayName("The look leaves the cards in the library, names none of them and goes on with the choice and the moves")
    void theLookGoesOnWithItsSteps() {
        Card first = createCard("Private card");
        Card second = createCard("Another private card");
        gd.playerDecks.get(player1Id).addAll(List.of(first, second));
        LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
        StackEntry entry = entryFor("Private look", effect);
        entry.setResolvingEffectIndex(0);

        handler.resolve(gd, entry, effect);

        assertThat(gd.playerDecks.get(player1Id)).containsExactly(first, second);
        assertThat(entry.getResolutionResults().outcome(StepKind.LOOK).objectIds())
                .containsExactly(first.getId(), second.getId());
        assertThat(entry.getEffectsToResolve()).containsAll(effect.followingSteps(1, 2, null));
        verify(gameLogService, never()).append(eq(gd),
                argThat((GameLogEntry line) -> line.plainText().toLowerCase().contains("private card")));
    }

    @Test
    @DisplayName("Begins the CHOOSE step as nothing, replacing an earlier choose step's outcome")
    void beginsAsNothing() {
        LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
        StackEntry entry = entryFor("Stress Dream", effect);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of(player1Id)));

        handler.resolve(gd, entry, effect);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).amount()).isZero();
    }
}
