package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "223")
public class GretchenTitchwillow extends Card {

    public GretchenTitchwillow() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{G}{U}",
                List.of(
                        new DrawCardEffect(1),
                        new MayEffect(
                                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.LAND), "a land card"),
                                "Put a land card from your hand onto the battlefield?")),
                "{2}{G}{U}: Draw a card. You may put a land card from your hand onto the battlefield."
        ));
    }
}
