package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

public class VenomLethalProtector extends Card {

    public VenomLethalProtector() {
        addTrigger(Triggers.attacks(), new MayEffect(SequenceEffect.of(
                new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))), Subjects.you()),
                new ConditionalEffect(HappenedThisWay.sacrificed(), SequenceEffect.of(
                        new DrawCardEffect(AmountThisWay.sacrificedManaValue()),
                        new MayEffect(PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                                        new CardIsPermanentPredicate(),
                                        new CardManaValueAtMostAmountPredicate(AmountThisWay.sacrificedManaValue()))),
                                "a permanent card with mana value X or less"),
                                "Put a permanent card with mana value X or less from your hand onto the battlefield?")))),
                "You may sacrifice another creature."));
    }
}
