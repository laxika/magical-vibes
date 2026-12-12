package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Tokens created with this creature": records the permanents {@code tokens} names as this resolves as created with the
 * ability's source, for the source's linked abilities that refer to them (CR 607.2c: Tetravus's "exile any number of
 * tokens created with this creature" names only the Tetravites its own counter ability made, its ruling). Put it after
 * the creation step, over {@code Subjects.createdThisResolution()}. The tokens stay created with the source after it
 * leaves the battlefield. Read by {@code ExileTokensCreatedWithSourceEffect}, {@code PermanentCreatedBySourcePredicate}
 * and {@code ExileTetraviteTokensToPutCountersOnSelfEffect}; nothing is recorded for an ability with no source
 * permanent.
 *
 * @param tokens the permanents created with the source ({@code Subjects.createdThisResolution()})
 */
public record LinkCreatedTokensToSourceEffect(PermanentSubject tokens) implements CardEffect {

    public LinkCreatedTokensToSourceEffect {
        Objects.requireNonNull(tokens, "tokens");
    }

    /** "Those tokens": every permanent an earlier step of the same resolution created. */
    public LinkCreatedTokensToSourceEffect() {
        this(Subjects.createdThisResolution());
    }
}
