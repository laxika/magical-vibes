package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Keyword;

/**
 * As-enters replacement effect (CR 614.1c): "This creature enters with [keyword]" ({@link #of(Keyword)}) or "... with
 * '[ability]'" ({@link #of(Ability)}). The permanent gains it as it enters, so it is on the battlefield before any ETB
 * trigger is collected. It is a persistent grant on the permanent rather than an ability of its card, so it survives
 * the permanent later becoming a copy of something else, and a permanent that becomes or enters as a copy of this one
 * does not have it (CR 707.2: other effects and counters are not copied).
 * <p>
 * Conditional variants ("If this creature was kicked, it enters with ... and with fear") wrap this in a
 * {@link ConditionalEffect} registered as a static ability. Handled in
 * {@code BattlefieldPlacementService} while the permanent enters; never goes on the stack.
 *
 * @param keyword the keyword it enters with, or {@code null}
 * @param ability the ability it enters with, or {@code null}; exactly one of the two is set
 */
public record EnterWithAbilityEffect(Keyword keyword, Ability ability) implements ReplacementEffect {

    public EnterWithAbilityEffect {
        if ((keyword == null) == (ability == null)) {
            throw new IllegalArgumentException("A permanent enters with either a keyword or an ability");
        }
    }

    public static EnterWithAbilityEffect of(Keyword keyword) {
        return new EnterWithAbilityEffect(keyword, null);
    }

    public static EnterWithAbilityEffect of(Ability ability) {
        return new EnterWithAbilityEffect(null, ability);
    }
}
