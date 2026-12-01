package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "KTK", collectorNumber = "49")
public class PearlLakeAncient extends Card {

    public PearlLakeAncient() {
        addStaticEffect(new CantBeCounteredEffect());

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        ReturnPermanentToHandCost.youControl(3, new PermanentIsLandPredicate(), "lands you control"),
                        ReturnToHandEffect.self()
                ),
                "Return three lands you control to their owner's hand: Return this creature to its owner's hand."
        ));
    }
}
