package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

@CardRegistration(set = "MAR", collectorNumber = "1")
@CardRegistration(set = "OMB", collectorNumber = "1")
@CardRegistration(set = "C14", collectorNumber = "4")
@CardRegistration(set = "MKC", collectorNumber = "58")
public class Comeuppance extends Card {

    public Comeuppance() {
        Condition fromCreature = new TriggeringPermanentMatches(new PermanentIsCreaturePredicate());
        addSpellEffect(PreventDamageEffect.toYouAnd(
                        Subjects.controlledBy(Subjects.you(), new PermanentIsPlaneswalkerPredicate()))
                .fromSourcesOpponentsControl()
                .andThen(PreventionRider.forEachSource(
                        new ConditionalEffect(fromCreature,
                                DealDamageEffect.to(Subjects.triggering(), new EventValue())),
                        new ConditionalEffect(new NotCondition(fromCreature),
                                DealDamageEffect.to(Subjects.triggeringPlayer(), new EventValue())))));
    }
}
