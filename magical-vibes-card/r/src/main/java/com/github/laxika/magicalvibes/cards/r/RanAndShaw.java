package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.effect.AwardManaUntilEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "150")
public class RanAndShaw extends Card {

    public RanAndShaw() {
        var dragonOrLesson = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.DRAGON),
                new CardSubtypePredicate(CardSubtype.LESSON)));
        // "When Ran and Shaw enter, if you cast them and there are three or more Dragon and/or Lesson
        // cards in your graveyard, create a token that's a copy of Ran and Shaw, except it's not legendary."
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new AllOf(List.of(new WasCast(true), Conditions.cardsInGraveyardAtLeast(3, dragonOrLesson)))),
                CreateTokenCopyOfTargetPermanentEffect.sourceCopy().except(CopyExceptions.notLegendary()));

        // Firebending 2.
        addTrigger(Triggers.attacks(), new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 2));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{R}",
                List.of(BoostEffect.permanentsYouControl(2, 0,
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON))),
                "{3}{R}: Dragons you control get +2/+0 until end of turn."
        ));
    }
}
