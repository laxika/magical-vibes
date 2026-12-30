package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.t.TempleOfCivilization;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MultiplyTokenCreationEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "26")
@CardRegistration(set = "LCI", collectorNumber = "314")
public class OjerTaqDeepestFoundation extends Card {

    public OjerTaqDeepestFoundation() {
        setBackFaceCard(new TempleOfCivilization());

        addStaticEffect(new MultiplyTokenCreationEffect(3, true));
        addTrigger(Triggers.dies(ObjectRelation.THIS), new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped().enteringTransformed());
    }

    @java.lang.Override
    public String getBackFaceClassName() {
        return "TempleOfCivilization";
    }
}
