package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "137")
@CardRegistration(set = "MOM", collectorNumber = "298")
public class EtaliPrimalConqueror extends Card {

    public EtaliPrimalConqueror() {
        setBackFaceCard(new EtaliPrimalSickness());

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsFromTopUntilEffect.untilNonland(Subjects.eachPlayer()),
                CastCardsWithoutPayingManaCostEffect.anyNumber(
                        Subjects.cardsThisWay(StepKind.EXILE, ExileCardsFromTopUntilEffect.NONLAND)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{9}{G/P}",
                List.of(new TransformSelfEffect()),
                "{9}{G/P}: Transform Etali. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    @Override
    public String getBackFaceClassName() {
        return "EtaliPrimalSickness";
    }
}
