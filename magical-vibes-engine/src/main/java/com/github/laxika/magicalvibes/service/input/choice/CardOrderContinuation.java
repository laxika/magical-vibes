package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardOrderContext;

import java.util.List;

/**
 * A {@link ChoiceContinuation} for a card order ({@code PendingInteraction.LibraryReorder}) with context {@code C}; the
 * answer is the prompt's cards, each once, in the chosen order.
 */
public interface CardOrderContinuation<C extends CardOrderContext> extends ChoiceContinuation<C, List<Card>> {
}
