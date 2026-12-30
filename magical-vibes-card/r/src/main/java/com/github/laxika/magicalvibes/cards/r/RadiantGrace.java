package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "VOW", collectorNumber = "31")
@CardRegistration(set = "DBL", collectorNumber = "298")
public class RadiantGrace extends Card {

    public RadiantGrace() {
        setBackFaceCard(new RadiantRestraints());

        target(TargetFilters.creature())
                .addStaticEffect(new AttachedBoostEffect(
                        new Fixed(1),
                        new Fixed(0),
                        Subjects.attachedCreature()))
                .addStaticEffect(new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.attachedCreature()));
        addTrigger(Triggers.dies(ObjectRelation.ENCHANTED),
                new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()).underControlOf(Subjects.you()).enteringTransformed()
                        .attachedTo(Subjects.targetOpponent()));
    }

    @Override
    public String getBackFaceClassName() {
        return "RadiantRestraints";
    }
}
