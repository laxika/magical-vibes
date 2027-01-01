package com.github.laxika.magicalvibes.cards.b;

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
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DMC", collectorNumber = "9")
@CardRegistration(set = "DMC", collectorNumber = "85")
public class BladewingDeathlessTyrant extends Card {

    public BladewingDeathlessTyrant() {
        addTrigger(Triggers.dealsCombatDamageToPlayerOrPlaneswalker(),
                CreateTokenEffect.creature("Zombie Knight", 2, 2, CardColor.BLACK,
                        CardSubtype.ZOMBIE, CardSubtype.KNIGHT)
                        .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER))
                        .withKeywords(Keyword.MENACE));
    }
}
