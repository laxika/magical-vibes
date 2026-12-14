package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.StepKind;

import java.util.Objects;

/**
 * Matches a card the {@code kind} step of the resolution acted on, as the card it became there ("target creature card
 * exiled this way" of a "when you do" ability, Espers to Magicite): read from the step results of the stack entry
 * judging it, a reflexive ability's being those of the resolution that made it (CR 603.12). Its target is chosen
 * against them as the ability goes on the stack (CR 603.3d) and checked against them again as it resolves; both bind it
 * with the card ({@code PredicateEvaluationService.bindCardsThisWay}). Elsewhere, with no step results, it matches
 * nothing.
 *
 * @param kind the step whose cards match ({@code StepKind.EXILE} for "exiled this way")
 */
public record CardThisWayPredicate(StepKind kind) implements CardPredicate {

    public CardThisWayPredicate {
        Objects.requireNonNull(kind, "kind");
    }
}
