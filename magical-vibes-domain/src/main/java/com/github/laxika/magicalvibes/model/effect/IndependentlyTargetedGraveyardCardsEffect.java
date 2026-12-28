package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;

/** Takes one target card in a graveyard for each of several filters, each a target word of its own. */
public interface IndependentlyTargetedGraveyardCardsEffect extends CardEffect {

    /** The filters of the target words, in the order in which they are announced. */
    List<CardPredicate> targetFilters();

    /** Whether each of the target words may be declined ("up to one"). */
    @Override
    default boolean hasOptionalTarget() {
        return graveyardTargets().stream().allMatch(group -> new Fixed(0).equals(group.min()));
    }
}
