package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INR", collectorNumber = "40")
@CardRegistration(set = "MID", collectorNumber = "35")
@CardRegistration(set = "DBL", collectorNumber = "35")
public class SoulGuideGryff extends Card {

    public SoulGuideGryff() {
        // When this creature enters, exile up to one target card from a graveyard.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 1)));
    }
}
