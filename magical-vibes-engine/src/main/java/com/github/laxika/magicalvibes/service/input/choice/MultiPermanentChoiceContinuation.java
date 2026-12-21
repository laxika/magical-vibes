package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;

import java.util.List;
import java.util.UUID;

/**
 * A {@link ChoiceContinuation} for a multi-permanent choice ({@code PendingInteraction.MultiPermanentChoice}) with
 * context {@code C}; the answer is the chosen ids, distinct, offered and as many as the context's
 * {@link MultiPermanentChoiceContext#selectionCount(int) selection count} allows.
 */
public interface MultiPermanentChoiceContinuation<C extends MultiPermanentChoiceContext>
        extends ChoiceContinuation<C, List<UUID>> {
}
