package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivatedAbilityCostEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "163")
@CardRegistration(set = "WOE", collectorNumber = "354")
public class BlossomingTortoise extends Card {

    public BlossomingTortoise() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SequenceEffect.of(new MillEffect(3, Subjects.you()), returnLandEffect()));
        addTrigger(Triggers.attacks(),
                SequenceEffect.of(new MillEffect(3, Subjects.you()), returnLandEffect()));
        addStaticEffect(new ReduceActivatedAbilityCostEffect(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsLandPredicate(),
                        new PermanentControlledBySourceControllerPredicate())), 1));
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl(),
                new PermanentIsLandPredicate()));
    }

    private SequenceEffect returnLandEffect() {
        return PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.LAND),
                "a land card",
                PutCardsOntoBattlefieldEffect::enteringTapped);
    }
}
