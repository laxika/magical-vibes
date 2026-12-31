package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerTestFixtures;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreaturePositioningSupportTest {

    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final InteractionHandlerRegistry interactions = mock(InteractionHandlerRegistry.class);
    private final CreaturePositioningSupport support = new CreaturePositioningSupport(gameQueryService, interactions);

    private GameData gd;
    private UUID controllerId;
    private Permanent resident;
    private Permanent entering;

    @BeforeEach
    void setUp() {
        var game = EffectHandlerTestFixtures.newTwoPlayerGameData(false);
        gd = game.gameData();
        controllerId = game.player1Id();
        resident = creature();
        entering = creature();
        gd.playerBattlefields.get(controllerId).add(resident);
        when(gameQueryService.withQueryScope(same(gd), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        when(gameQueryService.isCreature(same(gd), any())).thenReturn(true);
        when(gameQueryService.entersAsCreature(any(), any(), any())).thenReturn(true);
    }

    private static Permanent creature() {
        Card card = new Card();
        card.setName("Test Creature");
        card.setType(CardType.CREATURE);
        return new Permanent(card);
    }

    private static void printPositioningOn(Permanent permanent) {
        Card card = new Card();
        card.setType(CardType.CREATURE);
        card.setKeywords(Set.of(Keyword.POSITIONING));
        permanent.setCard(card);
    }

    private boolean beginEntryChoice() {
        return support.beginEntryChoice(gd, new BattlefieldEntryRequest(controllerId, entering, Set.of(), List.of(), 0,
                false, List.of()));
    }

    @Test
    @DisplayName("An entering creature gets no position choice without positioning, and nothing is worked out for it")
    void worksNothingOutWithoutPositioning() {
        assertThat(beginEntryChoice()).isFalse();

        verify(gameQueryService, never()).withQueryScope(same(gd), any());
        verify(gameQueryService, never()).isCreature(any(), any());
        verify(interactions, never()).begin(any(), any());
    }

    @Test
    @DisplayName("An entering creature's controller chooses its position while a creature there has positioning")
    void asksForAPositionWhileACreatureHasPositioning() {
        printPositioningOn(resident);
        when(gameQueryService.hasKeyword(gd, resident, Keyword.POSITIONING)).thenReturn(true);

        assertThat(beginEntryChoice()).isTrue();

        verify(gameQueryService, times(1)).withQueryScope(same(gd), any());
        verify(interactions).begin(same(gd), any(PendingInteraction.ColorChoice.class));
    }
}
