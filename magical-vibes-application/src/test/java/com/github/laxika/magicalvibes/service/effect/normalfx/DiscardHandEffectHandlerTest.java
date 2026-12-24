package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.LibraryEvent;import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.github.laxika.magicalvibes.model.effect.Subjects;

class DiscardHandEffectHandlerTest extends AbstractPlayerInteractionHandlerTest {

    @Test
    @DisplayName("Discards all cards from hand to graveyard")
    void discardsAllCards() {
        Card card = createCard("One with Nothing");
        Card handCard1 = createCard("Mountain");
        Card handCard2 = createCard("Forest");
        gd.playerHands.get(player1Id).addAll(List.of(handCard1, handCard2));
        StackEntry entry = createEntry(card, player1Id, List.of(new DiscardHandEffect()));

        resolveEffect(gd, entry, new DiscardHandEffect());

        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        assertThat(entry.getEventValue()).isEqualTo(2);
        verify(graveyardService).discardCard(eq(gd), eq(player1Id), eq(handCard1), eq(false), any());
        verify(graveyardService).discardCard(eq(gd), eq(player1Id), eq(handCard2), eq(false), any());
        assertThat(gd.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()))
                .filteredOn(LibraryEvent.Discarded.class::isInstance)
                .extracting(event -> ((LibraryEvent.Discarded) event).card())
                .containsExactly(handCard1, handCard2);
        assertThat(gd.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()))
                .filteredOn(LibraryEvent.DiscardedCards.class::isInstance)
                .singleElement()
                .satisfies(event -> assertThat(((LibraryEvent.DiscardedCards) event).cards())
                        .containsExactly(handCard1, handCard2));
    }

    @Test
    @DisplayName("Returns the number of cards discarded")
    void returnsDiscardCount() {
        Card handCard1 = createCard("Mountain");
        Card handCard2 = createCard("Forest");
        gd.playerHands.get(player1Id).addAll(List.of(handCard1, handCard2));

        int discardCount = new DiscardHandEffectHandler(gameLogService,
                new SubjectResolutionService(gameQueryService, predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)),
                gameQueryService, support)
                .discardHand(gd, player1Id, player1Id, "One with Nothing");

        assertThat(discardCount).isEqualTo(2);
    }

    @Test
    @DisplayName("Does nothing with empty hand")
    void doesNothingWithEmptyHand() {
        Card card = createCard("One with Nothing");
        StackEntry entry = createEntry(card, player1Id, List.of(new DiscardHandEffect()));

        resolveEffect(gd, entry, new DiscardHandEffect());

        assertThat(entry.getEventValue()).isZero();
        verify(graveyardService, never()).discardCard(any(), any(), any(), anyBoolean(), any());
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("no cards to discard")));
    }

    @Test
    @DisplayName("Sets discardCausedByOpponent to false")
    void setsDiscardCausedByOpponent() {
        Card card = createCard("One with Nothing");
        gd.playerHands.get(player1Id).add(createCard("Mountain"));
        gd.discardCausedByOpponent = true;
        StackEntry entry = createEntry(card, player1Id, List.of(new DiscardHandEffect()));

        resolveEffect(gd, entry, new DiscardHandEffect());

        assertThat(gd.discardCausedByOpponent).isFalse();
    }

    @Test
    @DisplayName("Logs discard count correctly")
    void logsDiscardCount() {
        Card card = createCard("One with Nothing");
        gd.playerHands.get(player1Id).addAll(List.of(createCard("A"), createCard("B"), createCard("C")));
        StackEntry entry = createEntry(card, player1Id, List.of(new DiscardHandEffect()));

        resolveEffect(gd, entry, new DiscardHandEffect());

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("discards their hand") && logEntry.plainText().contains("3 cards")));
    }

    @Test
    @DisplayName("Discards every player in a target group")
    void discardsEveryTargetPlayer() {
        Card card = createCard("Wheel and Deal");
        DiscardHandEffect effect = new DiscardHandEffect(Subjects.targetPlayer());
        card.target(0, 2).addSpellEffect(effect);
        Card player1Card = createCard("Mountain");
        Card player2Card = createCard("Forest");
        gd.playerHands.get(player1Id).add(player1Card);
        gd.playerHands.get(player2Id).add(player2Card);
        org.mockito.Mockito.when(gameQueryService.canEffectCauseDiscard(org.mockito.ArgumentMatchers.eq(gd),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(player1Id))).thenReturn(true);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, player1Id,
                card.getName(), List.of(effect), 0, List.of(player1Id, player2Id));

        resolveEffect(gd, entry, effect);

        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        assertThat(gd.playerHands.get(player2Id)).isEmpty();
        verify(graveyardService).discardCard(eq(gd), eq(player1Id), eq(player1Card), eq(false), any());
        verify(graveyardService).discardCard(eq(gd), eq(player2Id), eq(player2Card), eq(false), any());
    }

    @Test
    @DisplayName("Discards nothing for a player whom the controller's effects can't cause to discard")
    void discardsNothingWhenOpponentEffectsCantCauseDiscard() {
        Card handCard = createCard("Forest");
        gd.playerHands.get(player2Id).add(handCard);
        when(gameQueryService.canEffectCauseDiscard(gd, player2Id, player1Id)).thenReturn(false);

        int discardCount = new DiscardHandEffectHandler(gameLogService,
                new SubjectResolutionService(gameQueryService, predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)),
                gameQueryService, support)
                .discardHand(gd, player2Id, player1Id, "Windfall");

        assertThat(discardCount).isZero();
        assertThat(gd.playerHands.get(player2Id)).containsExactly(handCard);
        verify(graveyardService, never()).discardCard(any(), any(), any(), anyBoolean(), any());
    }

    @Test
    @DisplayName("Opens its own discard step, counting the hand it discarded for its player")
    void opensItsOwnDiscardStep() {
        Card card = createCard("Tolarian Winds");
        Card handCard1 = createCard("Mountain");
        Card handCard2 = createCard("Forest");
        gd.playerHands.get(player1Id).addAll(List.of(handCard1, handCard2));
        StackEntry entry = createEntry(card, player1Id, List.of(new DiscardHandEffect()));
        entry.recordStep(StepKind.DISCARD, StepOutcome.ofObjects(List.of(createCard("Swamp").getId()),
                List.of(player2Id)));
        gd.resolvingEntry = entry;

        resolveEffect(gd, entry, new DiscardHandEffect());

        StepOutcome discarded = entry.getResolutionResults().outcome(StepKind.DISCARD);
        assertThat(discarded.objectIds()).containsExactly(handCard1.getId(), handCard2.getId());
        assertThat(discarded.amountByPlayer()).containsExactly(java.util.Map.entry(player1Id, 2));
    }
}
