package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "APC", collectorNumber = "84")
@CardRegistration(set = "VMA", collectorNumber = "224")
@CardRegistration(set = "UMA", collectorNumber = "177")
public class PenumbraWurm extends Card {

    public PenumbraWurm() {
        // When this creature dies, create a 6/6 black Wurm creature token with trample.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Wurm", 6, 6, CardColor.BLACK, CardSubtype.WURM)
                        .withKeywords(Keyword.TRAMPLE));
    }
}
