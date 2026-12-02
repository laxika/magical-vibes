package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;

@CardRegistration(set = "ELD", collectorNumber = "111")
@CardRegistration(set = "ELD", collectorNumber = "358")
public class WitchsVengeance extends Card {

    public WitchsVengeance() {
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(BoostEffect.allCreatures(-3, -3, new PermanentHasTypeChosenThisResolutionPredicate()));
    }
}
