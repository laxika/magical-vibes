package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "C14", collectorNumber = "8")
@CardRegistration(set = "VOC", collectorNumber = "88")
public class HallowedSpiritkeeper extends Card {

    public HallowedSpiritkeeper() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Spirit", 1, 1, CardColor.WHITE, CardSubtype.SPIRIT)
                        .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER))
                        .withKeywords(Keyword.FLYING));
    }
}
