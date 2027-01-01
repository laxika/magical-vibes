package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;

@CardRegistration(set = "MOR", collectorNumber = "129")
public class LuminescentRain extends Card {

    public LuminescentRain() {
        addSpellEffect(ChooseSubtypeAtResolutionEffect.creatureType());
        addSpellEffect(new GainLifeEffect(new Scaled(
                new PermanentCount(new PermanentHasTypeChosenThisResolutionPredicate(), CountScope.CONTROLLER), 2)));
    }
}
