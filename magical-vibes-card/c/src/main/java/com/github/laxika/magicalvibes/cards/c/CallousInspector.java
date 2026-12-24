package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TLA", collectorNumber = "89")
public class CallousInspector extends Card {

    public CallousInspector() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), SequenceEffect.of(
                DealDamageEffect.to(Subjects.you(), 1),
                CreateTokenEffect.ofClueToken(1).withInvestigate(false)));
    }
}
