package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;

import java.util.List;

/**
 * A {@link ChoiceContinuation} for a choice of cards ({@code PendingInteraction.HandCardPick} and
 * {@code PendingInteraction.CardPick}) with context {@code C}; the answer is the chosen cards, in the order they were
 * chosen: exactly one where the prompt asks for one, none when it may be declined and was.
 */
public interface CardChoiceContinuation<C extends CardChoiceContext> extends ChoiceContinuation<C, List<Card>> {
}
