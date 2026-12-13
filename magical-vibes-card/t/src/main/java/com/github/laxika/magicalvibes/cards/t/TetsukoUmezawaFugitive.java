package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesMatchingCantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "69")
@CardRegistration(set = "MUL", collectorNumber = "12")
@CardRegistration(set = "MUL", collectorNumber = "77")
@CardRegistration(set = "MUL", collectorNumber = "142")
@CardRegistration(set = "CMM", collectorNumber = "126")
@CardRegistration(set = "MOC", collectorNumber = "240")
@CardRegistration(set = "BLC", collectorNumber = "177")
@CardRegistration(set = "FRA", collectorNumber = "221")
public class TetsukoUmezawaFugitive extends Card {

    public TetsukoUmezawaFugitive() {
        addStaticEffect(new ControlledCreaturesMatchingCantBeBlockedEffect(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentPowerAtMostPredicate(1),
                        new PermanentToughnessAtMostPredicate(1)
                ))
        ));
    }
}
