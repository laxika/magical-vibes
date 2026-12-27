package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RNA", collectorNumber = "178")
@CardRegistration(set = "STA", collectorNumber = "61")
@CardRegistration(set = "WHO", collectorNumber = "237")
@CardRegistration(set = "WHO", collectorNumber = "828")
@CardRegistration(set = "DSC", collectorNumber = "88")
@CardRegistration(set = "LTC", collectorNumber = "267")
@CardRegistration(set = "LCC", collectorNumber = "270")
@CardRegistration(set = "SLD", collectorNumber = "2472")
@CardRegistration(set = "M3C", collectorNumber = "265")
@CardRegistration(set = "DMC", collectorNumber = "153")
@CardRegistration(set = "C20", collectorNumber = "216")
public class GrowthSpiral extends Card {

    public GrowthSpiral() {
        addSpellEffect(new DrawCardEffect(1));
        addSpellEffect(new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield?"
        ));
    }
}
