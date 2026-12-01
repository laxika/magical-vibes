package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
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
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShuffleTargetCardsFromGraveyardIntoLibraryEffectHandlerTest {

    @Mock
    private GameLogService gameLogService;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private GraveyardReturnSupport graveyardReturnSupport;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ShuffleTargetCardsFromGraveyardIntoLibraryEffectHandler handler;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        for (UUID id : List.of(player1Id, player2Id)) {
            gd.orderedPlayerIds.add(id);
            gd.playerIds.add(id);
            gd.playerGraveyards.put(id, Collections.synchronizedList(new ArrayList<>()));
            gd.playerDecks.put(id, Collections.synchronizedList(new ArrayList<>()));
        }
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        handler = new ShuffleTargetCardsFromGraveyardIntoLibraryEffectHandler(
                gameLogService, gameQueryService, graveyardReturnSupport);
    }

    private StackEntry entry(CardEffect effect, UUID targetId, List<UUID> targetCardIds) {
        Card source = new Card();
        source.setName("Source");
        return new StackEntry(StackEntryType.SORCERY_SPELL, source, player1Id, "Source",
                new ArrayList<>(List.of(effect)), 0, targetId, null, Map.of(), null, targetCardIds, List.of());
    }

    private Card cardIn(UUID ownerId) {
        Card card = new Card();
        card.setName("Graveyard Card");
        gd.playerGraveyards.get(ownerId).add(card);
        return card;
    }

    @Nested
    @DisplayName("Target player's graveyard")
    class TargetPlayersGraveyard {

        private final ShuffleTargetCardsFromGraveyardIntoLibraryEffect effect =
                ShuffleTargetCardsFromGraveyardIntoLibraryEffect.fromTargetPlayersGraveyard(null, 3);

        @Test
        @DisplayName("Moves only the targets in the target player's graveyard into that player's library")
        void movesTargetsFromTheTargetPlayersGraveyard() {
            Card theirs = cardIn(player2Id);
            Card mine = cardIn(player1Id);
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            StackEntry entry = entry(effect, player2Id, List.of(theirs.getId(), mine.getId()));

            handler.resolve(gd, entry, effect);

            verify(graveyardReturnSupport).processTargetedGraveyardTargets(eq(gd), eq(entry),
                    eq(List.of(theirs.getId())), eq(player2Id), any(), anyString(), anyString());
        }

        @Test
        @DisplayName("Moves nothing but still shuffles once graveyard cards can't be targeted")
        void untargetableCardsStayButTheLibraryIsShuffled() {
            Card theirs = cardIn(player2Id);
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(false);

            handler.resolve(gd, entry(effect, player2Id, List.of(theirs.getId())), effect);

            verifyNoInteractions(graveyardReturnSupport);
            verify(gameLogService).append(eq(gd), any());
            assertThat(gd.playerGraveyards.get(player2Id)).containsExactly(theirs);
        }

        @Test
        @DisplayName("Does nothing when no target player is left")
        void noTargetPlayerDoesNothing() {
            Card theirs = cardIn(player2Id);

            handler.resolve(gd, entry(effect, null, List.of(theirs.getId())), effect);

            verifyNoInteractions(graveyardReturnSupport, gameLogService, gameQueryService);
        }
    }

    @Nested
    @DisplayName("Controller's graveyard")
    class ControllersGraveyard {

        @Test
        @DisplayName("Moves the target cards into the controller's library")
        void movesTargetsIntoTheControllersLibrary() {
            var effect = ShuffleTargetCardsFromGraveyardIntoLibraryEffect.fromYourGraveyard(null, 3);
            Card mine = cardIn(player1Id);
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            StackEntry entry = entry(effect, null, List.of(mine.getId()));

            handler.resolve(gd, entry, effect);

            verify(graveyardReturnSupport).processTargetedGraveyardTargets(eq(gd), eq(entry),
                    eq(List.of(mine.getId())), eq(player1Id), any(), anyString(), anyString());
        }

        @Test
        @DisplayName("With no targets moves nothing")
        void noTargetsMovesNothing() {
            var effect = ShuffleTargetCardsFromGraveyardIntoLibraryEffect.fromYourGraveyard(null, 3);
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);

            handler.resolve(gd, entry(effect, null, List.of()), effect);

            verify(graveyardReturnSupport, never()).processTargetedGraveyardTargets(any(), any(), anyList(),
                    any(UUID.class), any(), anyString(), anyString());
        }

        @Test
        @DisplayName("An optional shuffle offers the \"you may\" as the next step, keeping the chosen targets")
        void optionalShuffleQueuesTheChoice() {
            var effect = ShuffleTargetCardsFromGraveyardIntoLibraryEffect.optional(null, 4);
            StackEntry entry = entry(effect, null, List.of());

            handler.resolve(gd, entry, effect);

            assertThat(entry.getEffectsToResolve()).hasSize(2);
            assertThat(entry.getEffectsToResolve().get(1)).isInstanceOfSatisfying(MayEffect.class, may ->
                    assertThat(may.wrapped()).isEqualTo(ShuffleTargetCardsFromGraveyardIntoLibraryEffect
                            .fromYourGraveyardAlwaysShuffling(null, 4)));
            verifyNoInteractions(graveyardReturnSupport);
        }

        @Test
        @DisplayName("An optional shuffle that skips without targets offers nothing when no card was chosen")
        void optionalWhenTargetedSkipsWithoutTargets() {
            var effect = ShuffleTargetCardsFromGraveyardIntoLibraryEffect.optionalWhenTargeted(null, 1);
            StackEntry entry = entry(effect, null, List.of());

            handler.resolve(gd, entry, effect);

            assertThat(entry.getEffectsToResolve()).containsExactly(effect);
        }
    }
}
