package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "126")
public class CinderheartGiant extends Card {

    public CinderheartGiant() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                ChoosePermanentsEffect.atRandom(1, Subjects.creaturesYourOpponentsControl(),
                        "a creature an opponent controls"),
                DealDamageEffect.to(Subjects.thisWay(StepKind.CHOOSE), 7));
    }
}
