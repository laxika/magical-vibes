package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "43")
public class TheTheoristJaceBeleren extends Card {

    public TheTheoristJaceBeleren() {
        // At the beginning of each opponent's draw step, you draw a card.
        addTrigger(Triggers.drawStep(ActivePlayer.OPPONENT), new DrawCardEffect(1));

        // +1: Create a 1/1 blue Illusion creature token.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new CreateTokenEffect(1, "Illusion", 1, 1,
                        CardColor.BLUE, List.of(CardSubtype.ILLUSION), Set.of(), Set.of())),
                "+1: Create a 1/1 blue Illusion creature token."
        ));

        // −2: For each opponent, return up to one target artifact or creature that player controls
        //     to its owner's hand.
        var artifactOrCreatureAnOpponentControls = new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate())),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))),
                "Target must be an artifact or creature an opponent controls");
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(ReturnToHandEffect.target()),
                "−2: For each opponent, return up to one target artifact or creature that player controls to its owner's hand.",
                artifactOrCreatureAnOpponentControls,
                -2,
                null,
                null,
                List.of(),
                0,
                99
        ).withMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER));

        // −6: Draw three cards. Then put X +1/+1 counters on each creature you control,
        //     where X is the number of cards in your hand.
        addActivatedAbility(new ActivatedAbility(
                -6,
                List.of(
                        new DrawCardEffect(3),
                        PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE,
                                new CardsInHand(CountScope.CONTROLLER), new PermanentIsCreaturePredicate())
                ),
                "−6: Draw three cards. Then put X +1/+1 counters on each creature you control, where X is the number of cards in your hand."
        ));
    }
}
