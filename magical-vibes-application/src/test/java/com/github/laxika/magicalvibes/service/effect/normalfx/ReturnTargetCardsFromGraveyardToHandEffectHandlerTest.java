package com.github.laxika.magicalvibes.service.effect.normalfx;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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

@ExtendWith(MockitoExtension.class)
class ReturnTargetCardsFromGraveyardToHandEffectHandlerTest {

    @Mock
    private BattlefieldEntryService battlefieldEntryService;
    @Mock
    private PermanentRemovalService permanentRemovalService;
    @Mock
    private LegendRuleService legendRuleService;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private PlayerInputService playerInputService;
    @Mock
    private LifeSupport lifeSupport;
    @Mock
    private ExileService exileService;
    @Mock
    private GraveyardService graveyardService;
    @InjectMocks
    private GraveyardReturnSupport support;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ReturnTargetCardsFromGraveyardToHandEffectHandler returnTargetCardsToHandHandler;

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
        lenient().doAnswer(invocation -> {
            UUID handOwnerId = invocation.getArgument(2);
            Card card = invocation.getArgument(3);
            gd.addCardToHand(handOwnerId, card);
            return null;
        }).when(permanentRemovalService).addCardToHandFromGraveyard(
                eq(gd), any(UUID.class), any(UUID.class), any(Card.class));
        returnTargetCardsToHandHandler = new ReturnTargetCardsFromGraveyardToHandEffectHandler(support, null, null);

    }

    private static ReturnTargetCardsFromGraveyardToHandEffect upToTwoCards() {
        return new ReturnTargetCardsFromGraveyardToHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2), 4);
    }

    private static Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            return card;
        }

        // =========================================================================
        // describeFilter — static utility method
        // =========================================================================

    @Test
            @DisplayName("Returns multiple targeted cards from graveyard to hand")
            void returnsMultipleTargetedCardsToHand() {
                Card creature1 = createCard("Grizzly Bears");
                Card creature2 = createCard("Llanowar Elves");
                gd.playerGraveyards.get(player1Id).addAll(List.of(creature1, creature2));

                ReturnTargetCardsFromGraveyardToHandEffect effect = upToTwoCards();
                StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, createCard("Morbid Plunder"),
                        player1Id, "Morbid Plunder", List.of(effect))
                        .targetCardIds(List.of(creature1.getId(), creature2.getId())).build();

                when(gameQueryService.findCardInGraveyardById(gd, creature1.getId())).thenReturn(creature1);
                when(gameQueryService.findCardInGraveyardById(gd, creature2.getId())).thenReturn(creature2);

                returnTargetCardsToHandHandler.resolve(gd, entry, effect);

                assertThat(gd.playerGraveyards.get(player1Id)).isEmpty();
                assertThat(gd.playerHands.get(player1Id)).extracting(Card::getName)
                        .containsExactlyInAnyOrder("Grizzly Bears", "Llanowar Elves");
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("Grizzly Bears") && logEntry.plainText().contains("Llanowar Elves")
                                && logEntry.plainText().contains("graveyard to hand")));
            }

            @Test
            @DisplayName("Does nothing when no targets are selected")
            void doesNothingWhenNoTargets() {
                ReturnTargetCardsFromGraveyardToHandEffect effect = upToTwoCards();
                StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, createCard("Morbid Plunder"),
                        player1Id, "Morbid Plunder", List.of(effect))
                        .targetCardIds(List.of()).build();

                returnTargetCardsToHandHandler.resolve(gd, entry, effect);

                verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
            }

            @Test
            @DisplayName("Silently skips cards no longer in graveyard")
            void skipsCardsNoLongerInGraveyard() {
                Card creature1 = createCard("Grizzly Bears");
                Card creature2 = createCard("Llanowar Elves");
                // Only creature1 is still in graveyard
                gd.playerGraveyards.get(player1Id).add(creature1);

                ReturnTargetCardsFromGraveyardToHandEffect effect = upToTwoCards();
                StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, createCard("Morbid Plunder"),
                        player1Id, "Morbid Plunder", List.of(effect))
                        .targetCardIds(List.of(creature1.getId(), creature2.getId())).build();

                when(gameQueryService.findCardInGraveyardById(gd, creature1.getId())).thenReturn(creature1);
                when(gameQueryService.findCardInGraveyardById(gd, creature2.getId())).thenReturn(null);

                returnTargetCardsToHandHandler.resolve(gd, entry, effect);

                assertThat(gd.playerHands.get(player1Id)).extracting(Card::getName)
                        .containsExactly("Grizzly Bears");
                assertThat(gd.playerGraveyards.get(player1Id)).isEmpty();
            }
}
