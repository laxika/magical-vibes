package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

/**
 * "Heist target opponent's library": the controller looks at three random nonland cards in that library (all of them
 * when there are fewer) and exiles one of them face down; they may look at and cast it for as long as it remains
 * exiled, spending mana as though it were mana of any type. Heist is not a library search. The target comes from
 * the entry's lone target or, as a chosen mode, from the mode's target.
 */
public record HeistTargetLibraryEffect() implements CardEffect {

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.harmful(TargetPredicates.player());
    }

    @Override
    public PlayerRelation targetPlayerRelation() {
        return PlayerRelation.OPPONENT;
    }
}
