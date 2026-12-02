package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;

@CardRegistration(set = "40K", collectorNumber = "9")
public class AndTheyShallKnowNoFear extends Card {

    public AndTheyShallKnowNoFear() {
        PermanentHasTypeChosenThisResolutionPredicate chosenType = new PermanentHasTypeChosenThisResolutionPredicate();
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(BoostEffect.creaturesYouControl(1, 0, chosenType));
        addSpellEffect(new GrantKeywordEffect(Keyword.INDESTRUCTIBLE,
                Subjects.narrowed(Subjects.creaturesYouControl(), chosenType)));
    }
}
