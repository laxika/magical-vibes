package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileReducedCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Cards chosen from among exiled ones")
class ExiledCardContinuationTest {

    private final ExileFreeCastQueueSupport freeCastQueue = mock(ExileFreeCastQueueSupport.class);
    private final ExileFreeCastSupport freeCast = mock(ExileFreeCastSupport.class);
    private final ExileReducedCastSupport reducedCast = mock(ExileReducedCastSupport.class);
    private final GraveyardReturnSupport graveyardReturnSupport = mock(GraveyardReturnSupport.class);
    private final InteractionHandlerRegistry interactions = mock(InteractionHandlerRegistry.class);
    private final ExiledCardContinuation continuation = new ExiledCardContinuation(freeCastQueue, freeCast, reducedCast,
            graveyardReturnSupport, interactions, mock(GameLogService.class));

    private Player alice;
    private UUID bobId;
    private GameData gameData;
    private Card three;
    private Card two;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bobId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.addAll(List.of(alice.getId(), bobId));
        gameData.orderedPlayerIds.addAll(List.of(alice.getId(), bobId));
        three = exiled("Three", "{3}");
        two = exiled("Two", "{2}");
    }

    private Card exiled(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost(manaCost);
        gameData.addToExile(alice.getId(), card);
        return card;
    }

    private Epilogue answer(CardChoiceContext context, Card... chosen) {
        continuation.validate(gameData, alice, context, List.of(chosen));
        return continuation.apply(gameData, alice, context, List.of(chosen));
    }

    @Test
    @DisplayName("Cards cast without paying go to the cast queue in the chosen order with both mana value limits")
    void castWithoutPaying() {
        assertThat(answer(new CardChoiceContext.CastWithoutPaying(5, 3), two, three)).isEqualTo(Epilogue.NONE);

        verify(freeCastQueue).castChosenSpellsWithoutPaying(gameData, alice, List.of(two.getId(), three.getId()));
        assertThat(gameData.pendingFreeCastManaValueBudget).isEqualTo(5);
        assertThat(gameData.pendingFreeCastSpellManaValueCap).isEqualTo(3);
    }

    @Test
    @DisplayName("Cards over the total mana value, or no longer in exile, are refused")
    void refusedCards() {
        assertThatThrownBy(() -> answer(new CardChoiceContext.CastWithoutPaying(4, null), two, three))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("total mana value");
        gameData.removeFromExile(two.getId());
        assertThatThrownBy(() -> answer(new CardChoiceContext.CastWithoutPaying(), two))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("no longer exiled");

        assertThat(gameData.pendingFreeCastManaValueBudget).isNull();
        verifyNoInteractions(freeCastQueue);
    }

    @Test
    @DisplayName("The copies not chosen leave exile and the chosen ones are cast as copies")
    void castCopies() {
        CardChoiceContext context = new CardChoiceContext.CastCopiesWithoutPaying(
                List.of(three.getId(), two.getId()), null);

        assertThat(answer(context, two)).isEqualTo(Epilogue.NONE);

        verify(freeCastQueue).queueCopiesForFreeCast(gameData, alice.getId(), List.of(two.getId()));
        assertThat(gameData.exiledCards(List.of(three.getId(), two.getId()))).containsExactly(two);
    }

    @Test
    @DisplayName("One card is cast without paying, and choosing none ends the choice")
    void castOneWithoutPaying() {
        CardChoiceContext context = new CardChoiceContext.CastOneWithoutPaying();

        assertThat(answer(context)).isEqualTo(Epilogue.FINISH);
        verifyNoInteractions(freeCast);
        assertThat(answer(context, two)).isEqualTo(Epilogue.NONE);
        verify(freeCast).castFromExileWithoutPaying(gameData, alice, two.getId());
    }

    @Test
    @DisplayName("One card is cast for its mana cost, and choosing none ends the choice")
    void castForManaCost() {
        CardChoiceContext context = new CardChoiceContext.CastForManaCost();

        assertThat(answer(context)).isEqualTo(Epilogue.FINISH);
        verifyNoInteractions(reducedCast);
        assertThat(answer(context, two)).isEqualTo(Epilogue.NONE);
        verify(reducedCast).castFromExileWithNormalCostDuringResolution(gameData, alice, two.getId());
    }

    @Test
    @DisplayName("Only the chosen card may be played later, by the player who chose it")
    void mayPlayExiledCard() {
        assertThat(answer(new CardChoiceContext.MayPlayExiledCard(Duration.UNTIL_END_OF_TURN, false,
                AnyManaSpending.NONE), two)).isEqualTo(Epilogue.FINISH);

        assertThat(gameData.exilePlayPermissionHolders()).containsOnlyKeys(two.getId())
                .containsValue(alice.getId());
    }

    @Test
    @DisplayName("The chosen land leaves exile for the battlefield; choosing none leaves every card exiled")
    void putOntoBattlefield() {
        CardChoiceContext context = new CardChoiceContext.PutOntoBattlefield();

        assertThat(answer(context)).isEqualTo(Epilogue.FINISH);
        verify(graveyardReturnSupport, never()).putCardOntoBattlefieldFromExile(any(), any(), any());
        assertThat(answer(context, two)).isEqualTo(Epilogue.FINISH);
        verify(graveyardReturnSupport).putCardOntoBattlefieldFromExile(gameData, alice.getId(), two);
        assertThat(gameData.exiledCards(List.of(three.getId(), two.getId()))).containsExactly(three);
    }

    @Test
    @DisplayName("The other cards than the one set aside are offered to their caster, and with none left the choice ends")
    void setAsideThenCastOthers() {
        when(freeCastQueue.offerFaces(eq(gameData), any(), any())).thenReturn(true);

        assertThat(answer(new CardChoiceContext.SetAsideThenCastOthers(bobId, List.of(three.getId(), two.getId()), 2),
                three)).isEqualTo(Epilogue.NEXT_PROMPT);
        ArgumentCaptor<PendingInteraction> next = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactions).begin(eq(gameData), next.capture());
        PendingInteraction.CardPick pick = (PendingInteraction.CardPick) next.getValue();
        assertThat(pick.playerId()).isEqualTo(bobId);
        assertThat(pick.cards()).containsExactly(two);

        assertThat(answer(new CardChoiceContext.SetAsideThenCastOthers(bobId, List.of(three.getId()), 2), three))
                .isEqualTo(Epilogue.FINISH);
    }
}
