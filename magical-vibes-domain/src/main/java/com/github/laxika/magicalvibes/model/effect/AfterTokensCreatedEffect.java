package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * The rest of {@code effect}, which does something with the tokens it created: an instruction the engine inserts into
 * the resolving entry after the creation, whose tokens may enter only once replacements were ordered or an as-enters
 * choice was made. They are the {@code CREATE_TOKEN} step's outcome by then. No card has it itself.
 */
public record AfterTokensCreatedEffect(CardEffect effect) implements CardEffect {

    public AfterTokensCreatedEffect {
        Objects.requireNonNull(effect, "effect");
    }
}
