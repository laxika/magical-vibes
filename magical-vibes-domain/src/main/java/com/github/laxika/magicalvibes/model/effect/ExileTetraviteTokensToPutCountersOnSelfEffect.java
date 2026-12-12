package com.github.laxika.magicalvibes.model.effect;

/**
 * Tetravus, second upkeep trigger: "you may exile any number of tokens created with this creature.
 * If you do, put that many +1/+1 counters on this creature."
 *
 * <p>Resolves by prompting the source's controller (via a
 * {@link com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.ExileTetraviteTokensPutCountersOnSource}
 * multi-permanent choice) to pick any number of the tokens this permanent created and still on the
 * battlefield (tracked in {@code GameData.sourceCreatedTokens}); the chosen tokens are exiled and
 * that many +1/+1 counters are put on the source. Selecting none is the "you may … decline" case.
 * Paired with the first trigger's counter removal, whose tokens are recorded as created with the source
 * ({@code LinkCreatedTokensToSourceEffect}, CR 607.2c).
 */
public record ExileTetraviteTokensToPutCountersOnSelfEffect() implements CardEffect {
}
