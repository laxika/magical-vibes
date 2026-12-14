package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.effect.GainActivatedAbilitiesOfOwnCreaturesEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsPermanentPredicate;

@CardRegistration(set = "WAR", collectorNumber = "207")
@CardRegistration(set = "SLD", collectorNumber = "522")
@CardRegistration(set = "SLD", collectorNumber = "1246")
@CardRegistration(set = "RVR", collectorNumber = "205")
public class NicolBolasDragonGod extends Card {

    public NicolBolasDragonGod() {
        addStaticEffect(GainActivatedAbilitiesOfOwnCreaturesEffect.loyaltyAbilitiesOfOtherPlaneswalkers());

        addActivatedAbility(new ActivatedAbility(
                +1,
                // Each opponent chooses in turn order from the active player, then all chosen are exiled at once
                // (its ruling).
                List.of(new DrawCardEffect(1),
                        ChoosePermanentsEffect.eachChooses(Subjects.eachOpponent(), 1, Subjects.allPermanents(),
                                "a card from your hand or a permanent you control").andCardsInTheirHand(),
                        SequenceEffect.simultaneous(
                                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                                ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)))),
                "+1: You draw a card. Each opponent exiles a card from their hand or a permanent "
                        + "they control."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new DestroyTargetPermanentEffect()),
                "−3: Destroy target creature or planeswalker.",
                new PermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsPlaneswalkerPredicate()
                        )),
                        "Target must be a creature or planeswalker"
                )
        ));

        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(new ControllerLosesGameEffect(Subjects.except(
                        Subjects.eachOpponent(),
                        Subjects.matching(Subjects.eachOpponent(), new PlayerControlsPermanentPredicate(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentAllOfPredicate(List.of(
                                                new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY),
                                                new PermanentIsCreaturePredicate())),
                                        new PermanentIsPlaneswalkerPredicate()))))))),
                "−8: Each opponent who doesn't control a legendary creature or planeswalker loses the game."
        ));
    }
}
