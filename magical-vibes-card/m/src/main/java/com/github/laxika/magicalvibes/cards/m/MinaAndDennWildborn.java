package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PlaysAdditionalLandEachTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "OGW", collectorNumber = "156")
@CardRegistration(set = "SLD", collectorNumber = "1270")
@CardRegistration(set = "ZNC", collectorNumber = "94")
public class MinaAndDennWildborn extends Card {

    public MinaAndDennWildborn() {
        addStaticEffect(new PlaysAdditionalLandEachTurnEffect(1));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}{G}",
                List.of(
                        ReturnPermanentToHandCost.youControl(new PermanentIsLandPredicate(), "land you control"),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target())
                ),
                "{R}{G}, Return a land you control to its owner's hand: Target creature gains trample until end of turn.",
                TargetFilters.creature()
        ));
    }
}
