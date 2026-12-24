package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ISD", collectorNumber = "49")
@CardRegistration(set = "8ED", collectorNumber = "72")
@CardRegistration(set = "EXO", collectorNumber = "29")
@CardRegistration(set = "TPR", collectorNumber = "44")
@CardRegistration(set = "A25", collectorNumber = "52")
@CardRegistration(set = "SLD", collectorNumber = "403")
@CardRegistration(set = "WOT", collectorNumber = "17")
public class Curiosity extends Card {

    public Curiosity() {
        target(TargetFilters.creature())
                // Whenever enchanted creature deals damage to an opponent, you may draw a card.
                .addTrigger(Triggers.enchantedCreatureDealsDamageToOpponent(), new MayEffect(new DrawCardEffect(), "Draw a card?"));
    }
}
