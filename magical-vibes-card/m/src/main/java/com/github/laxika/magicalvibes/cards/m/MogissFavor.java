package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "107")
public class MogissFavor extends Card {

    public MogissFavor() {
        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(2, -1, Subjects.attachedCreature()));
        addCastingOption(new GraveyardCast(null, "{2}{B}", List.of(
                new ExileCardsFromGraveyardCost(2, null))));
    }
}
