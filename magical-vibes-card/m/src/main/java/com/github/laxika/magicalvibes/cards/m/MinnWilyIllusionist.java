package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentPower;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "AFC", collectorNumber = "16")
public class MinnWilyIllusionist extends Card {

    public MinnWilyIllusionist() {
        DynamicStaticBoostEffect illusionBoost = new DynamicStaticBoostEffect(
                new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.ILLUSION),
                        CountScope.CONTROLLER, true),
                new Fixed(0), Subjects.source());

        addTrigger(Triggers.youDrawSecondCardEachTurn(),
                new CreateTokenEffect(1, "Illusion", 1, 1, CardColor.BLUE,
                        List.of(CardSubtype.ILLUSION), Set.of(), Set.of(),
                        List.of(StaticAbility.of(illusionBoost))));

        CardEffect illusionDies = PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                        new CardIsPermanentPredicate(),
                        new CardManaValueAtMostAmountPredicate(new TriggeringPermanentPower(true)))),
                "a permanent card with mana value less than or equal to that creature's power");
        addTrigger(Triggers.dies(
                        new PermanentHasSubtypePredicate(CardSubtype.ILLUSION),
                        ObjectRelation.YOU_CONTROL),
                illusionDies);
    }
}
