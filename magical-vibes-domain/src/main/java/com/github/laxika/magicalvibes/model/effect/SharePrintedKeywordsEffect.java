package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Static ability: each of the named permanents has all printed keyword abilities of the others among them (Brigid,
 * Who's Seen Some Stuff's thoughtweft). A keyword a permanent only gained, or has through a copy effect, isn't
 * shared, and no permanent is given its own printed keywords again.
 *
 * <p>One effect for every keyword: a conditional grant per {@link com.github.laxika.magicalvibes.model.Keyword}
 * constant would make the layered pass order each of them against all the others (CR 613.8).</p>
 *
 * @param permanents the permanents sharing their keywords, a static set judged by the layered pass
 * @param filter     a further restriction on those permanents ({@code null} for none)
 */
public record SharePrintedKeywordsEffect(PermanentSubject permanents, PermanentPredicate filter)
        implements CardEffect {

    public SharePrintedKeywordsEffect {
        Objects.requireNonNull(permanents, "permanents");
        if (permanents.needsStackEntry()) {
            throw new IllegalArgumentException("A static ability names a static set: " + permanents);
        }
    }
}
