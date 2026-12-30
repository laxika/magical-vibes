package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JOU", collectorNumber = "48")
public class RiptideChimera extends Card {

    public RiptideChimera() {
        // At the beginning of your upkeep, return an enchantment you control to its owner's hand.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsEnchantmentPredicate(), "an enchantment you control"));
    }
}
