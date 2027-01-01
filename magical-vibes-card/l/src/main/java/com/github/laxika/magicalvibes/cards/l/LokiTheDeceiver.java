package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "86")
@CardRegistration(set = "MSC", collectorNumber = "407")
public class LokiTheDeceiver extends Card {

    public LokiTheDeceiver() {
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.VILLAIN),
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))),
                "Target must be another Villain you control"))
                .addTrigger(Triggers.attacks(), CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                        .except(CopyExceptions.withSubtypes(CardSubtype.ILLUSION).alsoNotLegendary())
                        .tappedAndAttacking().sacrificedAtNextEndStep());

        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.VILLAIN)),
                new DrawCardEffect());
    }
}
