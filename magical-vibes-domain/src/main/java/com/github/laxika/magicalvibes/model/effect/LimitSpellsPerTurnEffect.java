package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.function.UnaryOperator;

/**
 * Static effect: the players selected by {@code scope} can't cast more than {@code limit}
 * spells each turn. Enforced in {@code CastingPermissionService.isSpellLimitReached}; when several
 * limits apply to the same player the most restrictive (lowest) value wins. When
 * {@code spellFilter} is non-null, only matching spells count toward this limit.
 *
 * <p>Floated on a player by a resolution ({@link GrantStaticEffectToPlayerEffect}), {@code scope} is judged from that
 * player and the limit is fixed then (CR 608.2h): "you can cast only one more spell this turn" (Irencrag Feat) is one
 * more than the spells they have cast this turn. Printed on a permanent, the limit is a {@link Fixed} number.
 */
public record LimitSpellsPerTurnEffect(DynamicAmount limit, SpellLimitScope scope, CardPredicate spellFilter)
        implements AmountsFixedWhenFloatedEffect {

    public LimitSpellsPerTurnEffect(int maxSpells, SpellLimitScope scope, CardPredicate spellFilter) {
        this(new Fixed(maxSpells), scope, spellFilter);
    }

    public LimitSpellsPerTurnEffect(int maxSpells, SpellLimitScope scope) {
        this(maxSpells, scope, null);
    }

    public LimitSpellsPerTurnEffect(DynamicAmount limit, SpellLimitScope scope) {
        this(limit, scope, null);
    }

    /** The limit of an effect that is in force, whose number is fixed. */
    public int maxSpells() {
        return ((Fixed) limit).value();
    }

    @Override
    public CardEffect withAmountsFixed(UnaryOperator<DynamicAmount> fix) {
        return new LimitSpellsPerTurnEffect(fix.apply(limit), scope, spellFilter);
    }
}
