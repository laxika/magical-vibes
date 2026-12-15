package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "INV", collectorNumber = "34")
@CardRegistration(set = "C21", collectorNumber = "101")
@CardRegistration(set = "C17", collectorNumber = "71")
public class Rout extends Card {

    public Rout() {
        addCastingOption(new FlashSurchargeCast(2));
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate(), true));
    }
}
