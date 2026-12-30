package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "131")
public class KodamaOfTheCenterTree extends Card {

    public KodamaOfTheCenterTree() {
        PermanentCount spirits = new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.SPIRIT), CountScope.CONTROLLER);
        addStaticEffect(new SetPowerToughnessToAmountEffect(spirits, spirits));

        addTrigger(Triggers.dies(ObjectRelation.THIS), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardAllOfPredicate(List.of(
                        new CardSubtypePredicate(CardSubtype.SPIRIT),
                        CardStatAmountPredicate.manaValueAtMost(new DeterminedOnce(spirits))))),
                "Return target Spirit card to your hand?"));
    }
}
