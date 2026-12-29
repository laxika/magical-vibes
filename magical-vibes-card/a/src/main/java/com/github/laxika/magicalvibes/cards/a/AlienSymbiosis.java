package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SPM", collectorNumber = "50")
@CardRegistration(set = "OM1", collectorNumber = "49")
@CardRegistration(set = "MSC", collectorNumber = "791")
public class AlienSymbiosis extends Card {

    public AlienSymbiosis() {
        addCastingOption(new GraveyardCast(List.of(new DiscardCardTypeCost(null, null))));

        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(1, 1, Set.of(Keyword.MENACE), Subjects.attachedCreature()))
                .addStaticEffect(new GrantSubtypeEffect(CardSubtype.SYMBIOTE, Subjects.attachedCreature()));
    }
}
