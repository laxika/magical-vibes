package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LGN", collectorNumber = "142")
public class TribalForcemage extends Card {

    public TribalForcemage() {
        addMorph("{1}{G}");
        PermanentHasTypeChosenThisResolutionPredicate chosenType = new PermanentHasTypeChosenThisResolutionPredicate();
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS),
                new ChooseCreatureTypeAtResolutionEffect(),
                BoostEffect.allCreatures(2, 2, chosenType),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.narrowed(Subjects.allCreatures(), chosenType)));
    }
}
