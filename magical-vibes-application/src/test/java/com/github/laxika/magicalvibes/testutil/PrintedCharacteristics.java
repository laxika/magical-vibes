package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * Lets mocked services answer what a card's or cast's types are by its printed ones, for unit tests in which no effect
 * gives a card outside the battlefield another type.
 */
public final class PrintedCharacteristics {

    private PrintedCharacteristics() {
    }

    /** Has the mock {@code gameQueryService} answer its card type reads by the printed types. */
    public static void stubCardTypes(GameQueryService gameQueryService) {
        lenient().when(gameQueryService.cardHasType(any(), any(), any())).thenAnswer(call ->
                isPrinted(call.getArgument(0), call.getArgument(1)));
        lenient().when(gameQueryService.cardHasType(any(), any(), any(), any())).thenAnswer(call ->
                isPrinted(call.getArgument(0), call.getArgument(1)));
        lenient().when(gameQueryService.getCardTypes(any(), any(), any())).thenAnswer(call ->
                printedTypes(call.getArgument(0)));
        lenient().when(gameQueryService.getCardSubtypes(any(), any(), any())).thenAnswer(call ->
                call.getArgument(0) == null ? Set.of() : Set.copyOf(call.<Card>getArgument(0).getSubtypes()));
        lenient().when(gameQueryService.cardTypesAmong(any(), any(), any())).thenAnswer(call -> {
            Set<CardType> types = EnumSet.noneOf(CardType.class);
            if (call.getArgument(0) != null) {
                call.<Collection<Card>>getArgument(0).forEach(card -> types.addAll(printedTypes(card)));
            }
            return types;
        });
        lenient().when(gameQueryService.isSpellOfKind(any(), any(), any())).thenAnswer(call ->
                call.getArgument(2) != null && call.<Collection<StackEntryType>>getArgument(2).stream().map(StackEntryType::spellCardType)
                        .anyMatch(type -> type != null && call.<StackEntry>getArgument(1).getCard().hasType(type)));
    }

    /** Has the mock {@code predicates} judge earlier casts as the real service does, over {@code gameQueryService}. */
    public static void stubCasts(PredicateEvaluationService predicates, GameQueryService gameQueryService) {
        PredicateEvaluationService real = new PredicateEvaluationService(gameQueryService);
        lenient().when(predicates.matchesCast(any(), any(), any(), any())).thenAnswer(call ->
                real.matchesCast(call.getArgument(0), call.getArgument(1), call.getArgument(2), call.getArgument(3)));
    }

    /** Whether {@code card} has {@code type} printed; false for the null arguments a test's own stubbing call passes. */
    private static boolean isPrinted(Card card, CardType type) {
        return card != null && card.hasType(type);
    }

    private static Set<CardType> printedTypes(Card card) {
        Set<CardType> types = EnumSet.noneOf(CardType.class);
        if (card == null) {
            return types;
        }
        if (card.getType() != null) {
            types.add(card.getType());
        }
        types.addAll(card.getAdditionalTypes());
        return types;
    }
}
