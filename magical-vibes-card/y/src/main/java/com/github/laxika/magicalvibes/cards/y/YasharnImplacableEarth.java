package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PlayersCantPayLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZNR", collectorNumber = "240")
public class YasharnImplacableEarth extends Card {

    public YasharnImplacableEarth() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SearchLibraryEffect(
                CardPredicateUtils.basicLand(CardSubtype.FOREST)).andFor(CardPredicateUtils.basicLand(CardSubtype.PLAINS)));
        addStaticEffect(new PlayersCantPayLifeEffect(true,
                new PermanentNotPredicate(new PermanentIsLandPredicate())));
    }
}
