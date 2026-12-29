package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "M21", collectorNumber = "95")
@CardRegistration(set = "M21", collectorNumber = "356")
@CardRegistration(set = "GN3", collectorNumber = "46")
public class DemonicEmbrace extends Card {

    public DemonicEmbrace() {
        addCastingOption(new GraveyardCast(List.of(
                new PayLifeCost(3),
                new DiscardCardTypeCost(null, null))));

        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(3, 1, Set.of(Keyword.FLYING), Subjects.attachedCreature()))
                .addStaticEffect(new GrantSubtypeEffect(CardSubtype.DEMON, Subjects.attachedCreature()));
    }
}
