package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DFT", collectorNumber = "247")
public class WreckRemover extends Card {

    public WreckRemover() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                new GainLifeEffect(1));
        addTrigger(Triggers.attacks(),
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                new GainLifeEffect(1));
        addCycling("{2}");
    }
}
