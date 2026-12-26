package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What is targeting, as {@link TargetabilityService} judges it: a spell, or an ability with the object that has it (CR
 * 113.7). {@link TargetabilityService} builds it; a sweep over many targets builds it once.
 *
 * @param kind         a spell, or which kind of ability
 * @param card         the spell's card with the characteristics it has on the stack, or the card of the ability's source;
 *                     {@code null} when unknown
 * @param permanent    the permanent whose ability it is, as it last existed once it left the battlefield (CR 113.7a);
 *                     {@code null} for a spell and for a source that isn't a permanent (a card in a hand or a graveyard,
 *                     an emblem, a spell with a triggered ability)
 * @param controllerId the controller of the spell or ability
 * @param colors       the colors of the spell or of the ability's source
 * @param effects      the effects of the spell or ability, which its targets are declared by
 * @param filters      the restrictions on its targets that aren't declared by its effects
 */
public record TargetSource(Kind kind, Card card, Permanent permanent, UUID controllerId, Set<CardColor> colors,
                           List<CardEffect> effects, List<TargetFilter> filters) {

    public enum Kind {
        SPELL, ACTIVATED, TRIGGERED
    }

    public boolean isSpell() {
        return kind == Kind.SPELL;
    }

    /** This source with {@code effects} as the ones that declare its targets. */
    public TargetSource withEffects(List<CardEffect> effects) {
        return new TargetSource(kind, card, permanent, controllerId, colors, effects, filters);
    }

    /** This source with {@code filter} as the only restriction on its target, {@code null} for none. */
    public TargetSource withFilter(TargetFilter filter) {
        return new TargetSource(kind, card, permanent, controllerId, colors, effects,
                filter == null ? List.of() : List.of(filter));
    }
}
