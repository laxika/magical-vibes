package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.YesNoContext;

/**
 * A {@link ChoiceContinuation} for a yes/no question ({@code PendingInteraction.YesNoPick}) with context {@code C}; the
 * answer is whether it was accepted, which it is only when the prompt says it can be paid.
 */
public interface YesNoChoiceContinuation<C extends YesNoContext> extends ChoiceContinuation<C, Boolean> {
}
