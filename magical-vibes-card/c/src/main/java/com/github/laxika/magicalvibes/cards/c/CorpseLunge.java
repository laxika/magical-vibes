package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.SourceCardPower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost.OneCardRider;

@CardRegistration(set = "ISD", collectorNumber = "93")
public class CorpseLunge extends Card {

    public CorpseLunge() {
        addCastingCost(ExileCardsFromGraveyardCost.one(CardType.CREATURE).with(OneCardRider.X_IS_ITS_POWER));
        addSpellEffect(DealDamageEffect.toTargetCreature(SourceCardPower.ofExiledCostCard()));
    }
}
