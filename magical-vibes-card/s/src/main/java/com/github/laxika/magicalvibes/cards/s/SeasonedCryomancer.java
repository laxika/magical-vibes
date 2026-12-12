package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "38")
public class SeasonedCryomancer extends Card {

    public SeasonedCryomancer() {
        CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));

        // When this creature enters, draw two cards, then discard two cards. When you discard one or more nonland
        // cards this way, tap up to that many target creatures and put a stun counter on each of them.
        targetUpTo(AmountThisWay.discardedCards(nonland), TargetFilters.creature(), 100)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                        new DrawCardEffect(2),
                        new DiscardEffect(2, Subjects.you()),
                        new ConditionalEffect(
                                HappenedThisWay.toACard(StepKind.DISCARD, nonland),
                                new QueueReflexiveAbilityEffect(SequenceEffect.of(
                                        new TapPermanentsEffect(Subjects.target()),
                                        new PutCountersEffect(CounterType.STUN))))));

        // {3}{U}{U}, Exile this card from your graveyard: Draw two cards.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{U}{U}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        new DrawCardEffect(2)
                ),
                "{3}{U}{U}, Exile this card from your graveyard: Draw two cards."
        ));
    }
}
