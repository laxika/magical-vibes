package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.PermanentChoiceContext;

import java.util.UUID;

/**
 * A {@link ChoiceContinuation} for a single permanent or any-target choice ({@code PendingInteraction.PermanentChoice})
 * with context {@code C}; the answer is the chosen permanent's or player's id.
 */
public interface PermanentChoiceContinuation<C extends PermanentChoiceContext> extends ChoiceContinuation<C, UUID> {
}
