package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Min;
import com.github.laxika.magicalvibes.model.amount.SourceCharacteristicCount;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "TLA", collectorNumber = "171")
public class DiligentZookeeper extends Card {

    public DiligentZookeeper() {
        // Each non-Human creature you control gets +1/+1 for each of its creature types, to a maximum of 10.
        DynamicAmount creatureTypes = new Min(SourceCharacteristicCount.creatureTypes(), new Fixed(10));
        addStaticEffect(new DynamicStaticBoostEffect(creatureTypes, creatureTypes, Subjects.creaturesYouControl(),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)), true));
    }
}
