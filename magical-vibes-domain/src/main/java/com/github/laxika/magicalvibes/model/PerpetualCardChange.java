package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;

import java.util.Set;

/** One way a card changes perpetually, in every zone it is in from then on. */
public sealed interface PerpetualCardChange {

    /** It gets +{@code power}/+{@code toughness}. */
    record Boost(int power, int toughness) implements PerpetualCardChange {
    }

    /** It gains {@code keywords}. */
    record GainKeywords(Set<Keyword> keywords) implements PerpetualCardChange {

        public GainKeywords {
            keywords = Set.copyOf(keywords);
        }
    }

    /** It gains {@code ability}. */
    record GainAbility(Ability ability) implements PerpetualCardChange {
    }

    /** It gains {@code staticEffect}, which works as it enters the battlefield. */
    record GainStaticEffect(CardEffect staticEffect) implements PerpetualCardChange {
    }

    /** It gains the ability {@code grant} gives as it is cast; a grant it already has isn't added again. */
    record GainSpellCastingAbility(SpellCastingAbilityGrantingEffect grant) implements PerpetualCardChange {
    }

    /** It gains blitz, for its mana cost. */
    record GainBlitz() implements PerpetualCardChange {
    }

    /** Its noncombat damage is increased by {@code amount}. */
    record IncreaseNoncombatDamage(int amount) implements PerpetualCardChange {
    }

    /** It incorporates {@code manaCost}, which is added to its mana cost. */
    record IncorporateManaCost(String manaCost) implements PerpetualCardChange {
    }
}
