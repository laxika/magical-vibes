package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;

/**
 * A {@link ChoiceContinuation} for a choice of one card ({@code PendingInteraction.HandCardPick}) with context
 * {@code C}; the answer is the chosen card, or {@code null} when the prompt may be declined and was.
 */
public interface CardChoiceContinuation<C extends CardChoiceContext> extends ChoiceContinuation<C, Card> {
}
