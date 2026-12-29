package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "THB", collectorNumber = "114")
public class ScavengingHarpy extends Card {

    public ScavengingHarpy() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.OPPONENT_GRAVEYARD)));
    }
}
