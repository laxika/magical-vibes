package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.e.Enroot;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/** Carnivorous Cultivator // Enroot (FRA 100). */
@CardRegistration(set = "FRA", collectorNumber = "100")
public class CarnivorousCultivatorEnroot extends Card {

    public CarnivorousCultivatorEnroot() {
        setBackFaceCard(new Enroot());
        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
        // Whenever this creature deals combat damage to a player, return target land card from your graveyard to your hand.
        addTrigger(Triggers.dealsCombatDamageToPlayer(), ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.HAND)
                .filter(new CardTypePredicate(CardType.LAND))
                .targetGraveyard(true)
                .build());
    }

    @Override
    public String getBackFaceClassName() {
        return "Enroot";
    }
}
