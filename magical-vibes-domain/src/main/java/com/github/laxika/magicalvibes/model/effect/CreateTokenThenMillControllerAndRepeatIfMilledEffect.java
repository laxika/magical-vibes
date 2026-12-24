package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Creates a token, mills the controller, puts a loyalty counter on the source and repeats after a matching card is
 * milled. {@code bottomedMills} are the mills since the last one that didn't leave all its cards on the bottom of the
 * library, which a repetition of the process needs to notice that it can never stop (CR 104.4b); none on a card.
 */
public record CreateTokenThenMillControllerAndRepeatIfMilledEffect(
        CreateTokenEffect tokenEffect,
        CardPredicate repeatPredicate,
        Set<List<UUID>> bottomedMills
) implements CardEffect {

    public CreateTokenThenMillControllerAndRepeatIfMilledEffect {
        bottomedMills = Set.copyOf(bottomedMills);
    }

    public CreateTokenThenMillControllerAndRepeatIfMilledEffect(
            CreateTokenEffect tokenEffect, CardPredicate repeatPredicate) {
        this(tokenEffect, repeatPredicate, Set.of());
    }
}
