package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;


@CardRegistration(set = "OTJ", collectorNumber = "179")
public class RiseOfTheVarmints extends Card {

    public RiseOfTheVarmints() {
        addSpellEffect(CreateTokenEffect.creature("Varmint", 2, 1, CardColor.GREEN, CardSubtype.VARMINT)
                .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER)));

        // Plot {2}{G}
        addCastingOption(new AlternateHandCast("{2}{G}"));
    }
}
