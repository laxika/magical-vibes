package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "KHM", collectorNumber = "82")
@CardRegistration(set = "KHM", collectorNumber = "350")
@CardRegistration(set = "SCD", collectorNumber = "72")
public class CripplingFear extends Card {

    public CripplingFear() {
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(BoostEffect.allCreatures(-3, -3,
                new PermanentNotPredicate(new PermanentHasTypeChosenThisResolutionPredicate())));
    }
}
