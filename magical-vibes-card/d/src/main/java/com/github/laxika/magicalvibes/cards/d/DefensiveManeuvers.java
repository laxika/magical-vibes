package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;

@CardRegistration(set = "ONS", collectorNumber = "23")
public class DefensiveManeuvers extends Card {

    public DefensiveManeuvers() {
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(BoostEffect.allCreatures(0, 4, new PermanentHasTypeChosenThisResolutionPredicate()));
    }
}
