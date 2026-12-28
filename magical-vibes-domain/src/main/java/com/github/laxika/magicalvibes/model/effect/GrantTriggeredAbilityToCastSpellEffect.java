package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.AbilityEffects;
import java.util.Objects;

/**
 * Grants the spell that caused this trigger a temporary triggered ability as it enters the
 * battlefield.
 *
 * @param castThisWay "if you cast a creature spell this way, it gains ...": the spell the resolution's
 *                    {@code StepKind.CAST} step cast, if it matches this filter; {@code null} for the triggering spell
 */
public record GrantTriggeredAbilityToCastSpellEffect(Ability grantedAbility, CardPredicate castThisWay)
        implements CardEffect {

    public GrantTriggeredAbilityToCastSpellEffect(Ability grantedAbility) {
        this(grantedAbility, null);
    }

    /** "If you cast a [matching] spell this way, it gains [ability]". */
    public static GrantTriggeredAbilityToCastSpellEffect toSpellCastThisWay(Ability grantedAbility,
                                                                            CardPredicate spell) {
        return new GrantTriggeredAbilityToCastSpellEffect(grantedAbility, Objects.requireNonNull(spell, "spell"));
    }

    /** The effect of {@link #grantedAbility}, or {@code null} when there is none. */
    public CardEffect grantedEffect() {
        return grantedAbility == null ? null : AbilityEffects.effectsOf(grantedAbility).getFirst();
    }
}
