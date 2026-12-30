package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.amount.LifeLostThisTurn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TDC", collectorNumber = "1")
public class BetorAncestorsVoice extends Card {

    public BetorAncestorsVoice() {
        var otherCreatureYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())));

        // One ability of two target groups: the counters on up to one other target creature you control, the return
        // of up to one target creature card from your graveyard.
        CardEffect counters = new PutCountersEffect(
                CounterType.PLUS_ONE_PLUS_ONE,
                new LifeGainedThisTurn(CountScope.CONTROLLER));
        CardEffect returnCreature = new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                        CardStatAmountPredicate.manaValueAtMost(new LifeLostThisTurn(CountScope.CONTROLLER)))),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)).underControlOf(Subjects.you());
        addTrigger(Triggers.endStep(ActivePlayer.YOU), counters, returnCreature);
        target(new ControlledPermanentPredicateTargetFilter(
                otherCreatureYouControl, "Target must be another creature you control"), 0, 1)
                .bindEffect(counters);
        target(new GraveyardCardPredicateTargetFilter(new CardTypePredicate(CardType.CREATURE),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1)
                .bindEffect(returnCreature);
    }
}
