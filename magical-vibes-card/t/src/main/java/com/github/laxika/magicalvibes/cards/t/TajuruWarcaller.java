package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BFZ", collectorNumber = "195")
public class TajuruWarcaller extends Card {

    public TajuruWarcaller() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.ALLY),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                BoostEffect.creaturesYouControl(2, 2));
    }
}
