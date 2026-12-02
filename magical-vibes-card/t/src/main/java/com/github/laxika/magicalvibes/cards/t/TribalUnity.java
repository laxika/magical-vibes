package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;

@CardRegistration(set = "ONS", collectorNumber = "294")
@CardRegistration(set = "HOP", collectorNumber = "80")
public class TribalUnity extends Card {

    public TribalUnity() {
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(BoostEffect.allCreatures(new XValue(), new XValue(),
                new PermanentHasTypeChosenThisResolutionPredicate()));
    }
}
