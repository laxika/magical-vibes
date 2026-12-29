package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ECL", collectorNumber = "2")
public class RooftopPercher extends Card {

    public RooftopPercher() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2)),
                new GainLifeEffect(3));
    }
}
