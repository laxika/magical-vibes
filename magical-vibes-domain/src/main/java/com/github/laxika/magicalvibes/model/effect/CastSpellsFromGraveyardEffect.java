package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;

/**
 * Static effect that lets the controller cast matching spells from their graveyard for their
 * normal mana costs. It is read the same way from a permanent, a plane and an emblem (Jaya Ballard's,
 * Wrenn and Realmbreaker's). The permission is not flashback (CR 702.34a): the spell is cast for its
 * mana cost with its normal timing.
 *
 * @param exileAfterResolution whether a spell cast this way that would be put into its owner's graveyard
 *                             is exiled instead ("If a spell cast this way would be put into your graveyard,
 *                             exile it instead"); see {@link #exilingSpellsCastThisWay()}
 */
public record CastSpellsFromGraveyardEffect(CardPredicate filter, List<CastingCost> additionalCosts,
                                            CounterType enterWithCounter, int enterWithCounterCount,
                                            boolean onlyDuringControllerTurn,
                                            boolean requiresLifeLossAbilityMana,
                                            boolean exileAfterResolution)
        implements CastSpellsFromGraveyardPermission {

    public CastSpellsFromGraveyardEffect {
        additionalCosts = additionalCosts == null ? List.of() : List.copyOf(additionalCosts);
        if (enterWithCounterCount < 0) {
            throw new IllegalArgumentException("Counter count cannot be negative");
        }
        if (enterWithCounter == null && enterWithCounterCount != 0) {
            throw new IllegalArgumentException("A counter type is required when counters are added");
        }
    }

    public CastSpellsFromGraveyardEffect(CardPredicate filter, List<CastingCost> additionalCosts,
                                         CounterType enterWithCounter, int enterWithCounterCount,
                                         boolean onlyDuringControllerTurn,
                                         boolean requiresLifeLossAbilityMana) {
        this(filter, additionalCosts, enterWithCounter, enterWithCounterCount, onlyDuringControllerTurn,
                requiresLifeLossAbilityMana, false);
    }

    public CastSpellsFromGraveyardEffect(CardPredicate filter) {
        this(filter, List.of(), null, 0, false, false);
    }

    public CastSpellsFromGraveyardEffect(CardPredicate filter, boolean requiresLifeLossAbilityMana) {
        this(filter, List.of(), null, 0, false, requiresLifeLossAbilityMana);
    }

    public CastSpellsFromGraveyardEffect(CardPredicate filter, List<CastingCost> additionalCosts,
                                         CounterType enterWithCounter, int enterWithCounterCount,
                                         boolean onlyDuringControllerTurn) {
        this(filter, additionalCosts, enterWithCounter, enterWithCounterCount, onlyDuringControllerTurn, false);
    }

    public CastSpellsFromGraveyardEffect(CardPredicate filter, List<? extends CastingCost> additionalCosts,
                                         CounterType enterWithCounter) {
        this(filter, List.copyOf(additionalCosts), enterWithCounter,
                enterWithCounter == null ? 0 : 1, false, false);
    }

    public CastSpellsFromGraveyardEffect(CardPredicate filter,
                                         List<? extends CastingCost> additionalCosts,
                                         boolean onlyDuringControllerTurn) {
        this(filter, List.copyOf(additionalCosts), null, 0, onlyDuringControllerTurn, false);
    }

    /**
     * This permission with "If a spell cast this way would be put into your graveyard, exile it instead": a
     * replacement on the spell's own move to the graveyard only, so a spell returned to its owner's hand while on
     * the stack goes there.
     */
    public CastSpellsFromGraveyardEffect exilingSpellsCastThisWay() {
        return new CastSpellsFromGraveyardEffect(filter, additionalCosts, enterWithCounter, enterWithCounterCount,
                onlyDuringControllerTurn, requiresLifeLossAbilityMana, true);
    }
}
