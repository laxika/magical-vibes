package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "272")
public class KarnGildedGuardian extends Card {

    public KarnGildedGuardian() {
        // When Karn enters, draw a card for each color among other artifacts you control.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new DrawCardEffect(new ColorsAmongControlledPermanents(
                new PermanentAllOfPredicate(List.of(new PermanentIsArtifactPredicate(),
                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()))))));
    }
}
