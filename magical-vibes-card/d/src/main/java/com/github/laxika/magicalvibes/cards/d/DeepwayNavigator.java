package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "214")
@CardRegistration(set = "ECL", collectorNumber = "370")
public class DeepwayNavigator extends Card {

    public DeepwayNavigator() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new UntapPermanentsEffect(
                Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.MERFOLK),
                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()))))));

        addStaticEffect(new ConditionalEffect(
                Conditions.attackedWithCreaturesThisTurnAtLeast(3, new CardSubtypePredicate(CardSubtype.MERFOLK)),
                new StaticBoostEffect(1, 0, Subjects.creaturesYouControl(),
                        new PermanentHasSubtypePredicate(CardSubtype.MERFOLK))));
    }
}
