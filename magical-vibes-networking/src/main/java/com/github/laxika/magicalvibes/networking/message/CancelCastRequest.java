package com.github.laxika.magicalvibes.networking.message;

/**
 * Gives up the cast whose question its sender is being asked ({@link InteractionPromptMessage#cast()} with
 * {@code cancellable}): a cast the player began is reversed with nothing paid and the card back where it was, the
 * player keeping priority (CR 734.1, 734.2); a cast an effect lets them make while it resolves is declined, and the
 * effect's "if you don't" follows.
 */
public record CancelCastRequest() {
}
