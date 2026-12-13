package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FRA", collectorNumber = "260")
public class GhaltaTheUnstoppable extends Card {

    public GhaltaTheUnstoppable() {
        // This spell costs {X} less to cast, where X is the greatest power among creatures you control.
        addStaticEffect(new ReduceOwnCastCostEffect(new GreatestPowerAmongControlled()));
        // Other creatures you control have trample.
        addStaticEffect(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.otherCreaturesYouControl()));
    }
}
