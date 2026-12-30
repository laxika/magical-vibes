package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "252")
public class AridArchway extends Card {

    private static final PermanentAllOfPredicate ANOTHER_DESERT = new PermanentAllOfPredicate(List.of(
            new PermanentHasSubtypePredicate(CardSubtype.DESERT),
            new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
    ));

    public AridArchway() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // When this land enters, return a land you control to its owner's hand. If another Desert
        // was returned this way, surveil 1.
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                ReturnToHandEffect.oneChosenBy(Subjects.you(), new PermanentIsLandPredicate(), "a land you control"),
                new ConditionalEffect(HappenedThisWay.toA(StepKind.RETURN, ANOTHER_DESERT), new SurveilEffect(1))));

        // {T}: Add {C}{C}.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.COLORLESS, 2)),
                "{T}: Add {C}{C}."
        ));
    }
}
