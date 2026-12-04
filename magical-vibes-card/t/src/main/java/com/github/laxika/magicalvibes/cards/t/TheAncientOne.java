package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "222")
@CardRegistration(set = "LCI", collectorNumber = "319")
public class TheAncientOne extends Card {

    public TheAncientOne() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attackOrBlock(
                new GraveyardCardThreshold(8, new CardIsPermanentPredicate()),
                "you have eight or more permanent cards in your graveyard"));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{U}{B}",
                List.of(
                        new DrawCardEffect(1),
                        new DiscardEffect(1, Subjects.you()),
                        new ConditionalEffect(HappenedThisWay.discarded(), QueueReflexiveAbilityEffect.withEventValue(
                                new MillEffect(new EventValue(), Subjects.targetPlayer()),
                                AmountThisWay.discardedManaValue()))),
                "{2}{U}{B}: Draw a card, then discard a card. When you discard a card this way, target "
                        + "player mills cards equal to its mana value."));
    }
}
