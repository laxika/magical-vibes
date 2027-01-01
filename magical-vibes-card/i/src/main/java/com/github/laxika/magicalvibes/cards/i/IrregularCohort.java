package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MH1", collectorNumber = "15")
public class IrregularCohort extends Card {

    public IrregularCohort() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Shapeshifter", 2, 2, CardSubtype.SHAPESHIFTER)
                        .withKeywords(Keyword.CHANGELING));
    }
}
