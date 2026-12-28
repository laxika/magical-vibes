package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExileCardsFromTopUntilEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private ExileService exileService;
    @Mock private GameLogService gameLogService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private GameQueryService gameQueryService;

    private ExileCardsFromTopUntilEffectHandler handler;
    private GameData gd;
    private UUID playerId;
    private StackEntry entry;
    private final CardPredicate permanentCard = new CardIsPermanentPredicate();

    @BeforeEach
    void setUp() {
        handler = new ExileCardsFromTopUntilEffectHandler(subjectResolutionService, predicateEvaluationService,
                exileService, gameLogService, amountEvaluationService, gameQueryService);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.playerIdToName.put(playerId, "Player1");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), playerId, "Source", List.of());
        lenient().when(amountEvaluationService.bindAmounts(eq(gd), any(CardPredicate.class), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private void library(Card... cards) {
        gd.playerDecks.put(playerId, new ArrayList<>(List.of(cards)));
    }

    private void stopsAt(ExileCardsFromTopUntilEffect until, Set<Card> matching) {
        when(subjectResolutionService.bindResolutionFilter(eq(gd), eq(entry), any(CardEffect.class),
                eq(until.until()))).thenReturn(until.until());
        when(subjectResolutionService.players(eq(gd), eq(entry), any(CardEffect.class), eq(until.library())))
                .thenReturn(List.of(playerId));
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(until.until()), any(), eq(gd),
                eq(playerId))).thenAnswer(invocation -> matching.contains(invocation.getArgument(0)));
    }

    @Nested
    @DisplayName("Until a number of matching cards are exiled")
    class UntilMatching {

        @Test
        @DisplayName("Exiles one card at a time until as many matching cards as counted are exiled, recording each")
        void stopsAtTheCountedMatch() {
            Card instant = card("Instant");
            Card firstLand = card("Land");
            Card sorcery = card("Sorcery");
            Card secondLand = card("Second land");
            Card leftOver = card("Left over");
            library(instant, firstLand, sorcery, secondLand, leftOver);
            var until = ExileCardsFromTopUntilEffect.untilMatching(Subjects.you(), permanentCard, new Fixed(2));
            when(amountEvaluationService.evaluate(eq(gd), eq(until.matches()), any())).thenReturn(2);
            stopsAt(until, Set.of(firstLand, secondLand));

            handler.resolve(gd, entry, until);

            assertThat(gd.playerDecks.get(playerId)).containsExactly(leftOver);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(instant.getId(), firstLand.getId(), sorcery.getId(), secondLand.getId());
            verify(exileService, never()).exileCard(gd, playerId, leftOver);
        }

        @Test
        @DisplayName("A library with fewer matching cards is exiled whole")
        void exilesTheWholeLibraryWhenTooFewMatch() {
            Card land = card("Land");
            Card instant = card("Instant");
            library(land, instant);
            var until = ExileCardsFromTopUntilEffect.untilMatching(Subjects.you(), permanentCard, new Fixed(3));
            when(amountEvaluationService.evaluate(eq(gd), eq(until.matches()), any())).thenReturn(3);
            stopsAt(until, Set.of(land));

            handler.resolve(gd, entry, until);

            assertThat(gd.playerDecks.get(playerId)).isEmpty();
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(land.getId(), instant.getId());
        }

        @Test
        @DisplayName("A count of zero exiles nothing")
        void zeroExilesNothing() {
            Card land = card("Land");
            library(land);
            var until = ExileCardsFromTopUntilEffect.untilMatching(Subjects.you(), permanentCard, new Fixed(0));
            when(subjectResolutionService.bindResolutionFilter(eq(gd), eq(entry), any(CardEffect.class),
                    eq(permanentCard))).thenReturn(permanentCard);
            when(amountEvaluationService.evaluate(eq(gd), eq(until.matches()), any())).thenReturn(0);

            handler.resolve(gd, entry, until);

            assertThat(gd.playerDecks.get(playerId)).containsExactly(land);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).isEmpty();
            verifyNoInteractions(exileService);
        }
    }

    @Nested
    @DisplayName("Until one matching card is exiled")
    class UntilOne {

        @Test
        @DisplayName("An amount in what stops it is read once, as the step begins")
        void amountInTheFilterIsReadOnce() {
            Card dear = card("Dear");
            Card cheap = card("Cheap");
            library(dear, cheap);
            CardPredicate lesser = new CardManaValueAtMostAmountPredicate(new EventValue());
            CardPredicate atMostTwo = new CardMaxManaValuePredicate(2);
            var until = new ExileCardsFromTopUntilEffect(Subjects.you(), lesser);
            when(amountEvaluationService.evaluate(eq(gd), eq(until.matches()), any())).thenReturn(1);
            when(subjectResolutionService.bindResolutionFilter(eq(gd), eq(entry), any(CardEffect.class),
                    eq(lesser))).thenReturn(lesser);
            when(amountEvaluationService.bindAmounts(eq(gd), eq(lesser), any())).thenReturn(atMostTwo);
            when(subjectResolutionService.players(eq(gd), eq(entry), any(CardEffect.class), eq(until.library())))
                    .thenReturn(List.of(playerId));
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(atMostTwo), any(), eq(gd),
                    eq(playerId))).thenAnswer(invocation -> invocation.getArgument(0) == cheap);

            handler.resolve(gd, entry, until);

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(dear.getId(), cheap.getId());
            verify(amountEvaluationService, times(1)).bindAmounts(any(), any(CardPredicate.class), any());
        }

        @Test
        @DisplayName("Stops at the first matching card")
        void stopsAtTheFirstMatch() {
            Card land = card("Land");
            Card creature = card("Creature");
            Card leftOver = card("Left over");
            library(land, creature, leftOver);
            var until = ExileCardsFromTopUntilEffect.untilNonland(Subjects.you());
            when(amountEvaluationService.evaluate(eq(gd), eq(until.matches()), any())).thenReturn(1);
            stopsAt(until, Set.of(creature));

            handler.resolve(gd, entry, until);

            assertThat(gd.playerDecks.get(playerId)).containsExactly(leftOver);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(land.getId(), creature.getId());
        }

        @Test
        @DisplayName("A player the subject names twice exiles only once")
        void eachPlayerExilesOnce() {
            Card creature = card("Creature");
            Card secondCreature = card("Second creature");
            library(creature, secondCreature);
            var until = ExileCardsFromTopUntilEffect.untilNonland(Subjects.you());
            when(amountEvaluationService.evaluate(eq(gd), eq(until.matches()), any())).thenReturn(1);
            when(subjectResolutionService.bindResolutionFilter(eq(gd), eq(entry), any(CardEffect.class),
                    eq(until.until()))).thenReturn(until.until());
            when(subjectResolutionService.players(eq(gd), eq(entry), any(CardEffect.class), eq(until.library())))
                    .thenReturn(List.of(playerId, playerId));
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(until.until()), any(), eq(gd),
                    eq(playerId))).thenReturn(true);

            handler.resolve(gd, entry, until);

            assertThat(gd.playerDecks.get(playerId)).containsExactly(secondCreature);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(creature.getId());
        }
    }
}
