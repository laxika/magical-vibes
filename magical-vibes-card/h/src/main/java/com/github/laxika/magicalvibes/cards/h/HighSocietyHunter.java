package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FDN", collectorNumber = "61")
@CardRegistration(set = "FDN", collectorNumber = "320")
@CardRegistration(set = "FDN", collectorNumber = "384")
@CardRegistration(set = "FDN", collectorNumber = "461")
public class HighSocietyHunter extends Card {

    public HighSocietyHunter() {
        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay(new SacrificePermanentCost(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
                )),
                "another creature", false), PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.ANOTHER), new DrawCardEffect());
    }
}
