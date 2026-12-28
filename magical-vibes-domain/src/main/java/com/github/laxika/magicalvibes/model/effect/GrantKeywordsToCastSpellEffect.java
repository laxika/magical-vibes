package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Keyword;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import java.util.Objects;
import java.util.Set;

/**
 * Grants keywords to the spell that caused the surrounding spell-cast trigger.
 * The grant is carried by the spell's stack entry and transferred to the permanent it becomes,
 * or consumed by spell-resolution logic when the granted keyword applies to a nonpermanent spell.
 *
 * <p>A {@code null} duration keeps the grant on the entering permanent as an entry grant. A
 * {@link Duration#UNTIL_YOUR_NEXT_TURN} duration is carried separately and lasts until the
 * start of the controller's next turn (Jade Orb of Dragonkind's hexproof on a Dragon).
 * {@link Duration#PERMANENT} is "it gains haste", with no duration.</p>
 *
 * @param castThisWay "if you cast a creature spell this way, it gains ...": the spell the resolution's
 *                    {@code StepKind.CAST} step cast, if it matches this filter; {@code null} for the triggering spell
 */
public record GrantKeywordsToCastSpellEffect(Set<Keyword> keywords, Duration duration, CardPredicate castThisWay)
        implements CardEffect {

    public GrantKeywordsToCastSpellEffect {
        keywords = Set.copyOf(keywords);
    }

    public GrantKeywordsToCastSpellEffect(Set<Keyword> keywords) {
        this(keywords, null);
    }

    public GrantKeywordsToCastSpellEffect(Set<Keyword> keywords, Duration duration) {
        this(keywords, duration, null);
    }

    /** "If you cast a [matching] spell this way, it gains [keywords]". */
    public static GrantKeywordsToCastSpellEffect toSpellCastThisWay(Set<Keyword> keywords, Duration duration,
                                                                    CardPredicate spell) {
        return new GrantKeywordsToCastSpellEffect(keywords, duration, Objects.requireNonNull(spell, "spell"));
    }
}
