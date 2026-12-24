package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "RAV", collectorNumber = "219")
@CardRegistration(set = "PC2", collectorNumber = "103")
@CardRegistration(set = "PCA", collectorNumber = "103")
@CardRegistration(set = "GK1", collectorNumber = "115")
@CardRegistration(set = "WOC", collectorNumber = "143")
public class PollenbrightWings extends Card {

    public PollenbrightWings() {
        target(TargetFilters.creature())
                .addStaticEffect(new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature()))
                .addTrigger(Triggers.enchantedCreatureDealsCombatDamageToPlayer(),
                        new CreateTokenEffect(new EventValue(), "Saproling", 1, 1,
                                CardColor.GREEN, List.of(CardSubtype.SAPROLING), Set.of(), Set.of()));
    }
}
