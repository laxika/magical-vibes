package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardThenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.github.laxika.magicalvibes.model.effect.Subjects;

class DiscardCardThenEffectHandlerTest extends AbstractPlayerInteractionHandlerTest {

    @Test
    @DisplayName("Begins filtered discard with thenEffect follow-up when matching cards exist")
    void beginsFilteredDiscardWithThenEffect() {
        Card card = createCard("Pack Guardian");
        Card land = createCard("Forest");
        Card creature = createCard("Bear");
        gd.playerHands.get(player1Id).add(land);
        gd.playerHands.get(player1Id).add(creature);

        CreateTokenEffect token = new CreateTokenEffect("Wolf", 2, 2,
                CardColor.GREEN, List.of(CardSubtype.WOLF), Set.of(), Set.of());
        DiscardCardThenEffect effect = new DiscardCardThenEffect(
                new CardTypePredicate(CardType.LAND), token, "a land card");
        StackEntry entry = createEntry(card, player1Id, List.of(effect));

        when(predicateEvaluationService.matchesCardPredicate(eq(land), any(), any(), any()))
                .thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(eq(creature), any(), any(), any()))
                .thenReturn(false);

        resolveEffect(gd, entry, effect);

        assertThat(gd.discardCausedByOpponent).isFalse();
        verify(playerInputService).beginDiscardChoice(eq(gd), eq(player1Id),
                argThat((List<Integer> indices) -> indices.equals(List.of(0))),
                anyString(), eq(1),
                argThat((DiscardFollowUp f) -> f.thenEffect() == token
                        && f.thenEffectSourceCard() == card));
    }

    @Test
    @DisplayName("Logs and does nothing when no matching cards in hand")
    void noMatchingCards() {
        Card card = createCard("Pack Guardian");
        Card creature = createCard("Bear");
        gd.playerHands.get(player1Id).add(creature);

        DiscardCardThenEffect effect = new DiscardCardThenEffect(
                new CardTypePredicate(CardType.LAND),
                new CreateTokenEffect("Wolf", 2, 2,
                        CardColor.GREEN, List.of(CardSubtype.WOLF), Set.of(), Set.of()),
                "a land card");
        StackEntry entry = createEntry(card, player1Id, List.of(effect));

        when(predicateEvaluationService.matchesCardPredicate(eq(creature), any(), any(), any()))
                .thenReturn(false);

        resolveEffect(gd, entry, effect);

        verify(playerInputService, never()).beginDiscardChoice(any(), any(), anyList(),
                anyString(), anyInt(), any());
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("no a land card to discard")));
    }

    @Test
    @DisplayName("Begins discard for the targeted permanent's controller")
    void beginsDiscardForTargetPermanentController() {
        Card card = createCard("Chain of Plasma");
        Card discard = createCard("Bear");
        gd.playerHands.get(player2Id).add(discard);
        UUID targetId = UUID.randomUUID();
        when(gameQueryService.findPermanentController(gd, targetId)).thenReturn(player2Id);
        when(predicateEvaluationService.matchesCardPredicate(eq(discard), isNull(), any(), any()))
                .thenReturn(true);

        CreateTokenEffect copy = new CreateTokenEffect("Copy", 1, 1,
                CardColor.BLUE, List.of(CardSubtype.ILLUSION), Set.of(), Set.of());
        DiscardCardThenEffect effect = new DiscardCardThenEffect(
                null, copy, "a card", Subjects.allOf(Subjects.targetPlayerDeclaredElsewhere(), Subjects.controllerOf(Subjects.target())), true);
        StackEntry entry = createEntryWithTarget(card, player1Id, List.of(effect), targetId);

        resolveEffect(gd, entry, effect);

        assertThat(gd.discardCausedByOpponent).isTrue();
        verify(playerInputService).beginDiscardChoice(eq(gd), eq(player2Id),
                argThat((List<Integer> indices) -> indices.equals(List.of(0))),
                anyString(), eq(1),
                argThat((DiscardFollowUp f) -> f.thenEffect() == copy
                        && targetId.equals(f.thenEffectTargetId())));
    }

    @Test
    @DisplayName("The follow-up carries the entry's triggering player for a reflexive \"that player controls\" target")
    void followUpCarriesTheTriggeringPlayer() {
        Card card = createCard("Dokuchi Silencer");
        Card creature = createCard("Bear");
        gd.playerHands.get(player1Id).add(creature);
        when(predicateEvaluationService.matchesCardPredicate(eq(creature), any(), any(), any())).thenReturn(true);

        DestroyTargetPermanentEffect destroy = new DestroyTargetPermanentEffect(
                new PermanentControlledByTriggeringPlayerPredicate());
        DiscardCardThenEffect effect = new DiscardCardThenEffect(
                new CardTypePredicate(CardType.CREATURE), destroy, "a creature card");
        StackEntry entry = createEntryWithTarget(card, player1Id, List.of(effect), player2Id);
        entry.setTriggeringPlayerId(player2Id);

        resolveEffect(gd, entry, effect);

        verify(playerInputService).beginDiscardChoice(eq(gd), eq(player1Id),
                argThat((List<Integer> indices) -> indices.equals(List.of(0))),
                anyString(), eq(1),
                argThat((DiscardFollowUp f) -> f.thenEffect() == destroy
                        && f.thenEffectTargetId() == null
                        && player2Id.equals(f.thenEffectTriggeringPlayerId())));
    }
}
