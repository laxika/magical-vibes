package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;

/** A {@link ChoiceContinuation} for a list choice ({@code PendingInteraction.ColorChoice}) with context {@code C}. */
public interface ListChoiceContinuation<C extends ChoiceContext> extends ChoiceContinuation<C, ListAnswer> {
}
