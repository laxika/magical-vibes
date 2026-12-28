package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WAR", collectorNumber = "1")
@CardRegistration(set = "SLD", collectorNumber = "253")
@CardRegistration(set = "SLD", collectorNumber = "501")
@CardRegistration(set = "MB2", collectorNumber = "3")
@CardRegistration(set = "RVR", collectorNumber = "1")
@CardRegistration(set = "BLC", collectorNumber = "73")
public class KarnTheGreatCreator extends Card {

    public KarnTheGreatCreator() {
        addStaticEffect(new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
                ))
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new AnimatePermanentsEffect(
                        new TargetManaValue(), new TargetManaValue(),
                        List.of(), Set.of(), null, Set.of(),
                        Subjects.target(), Duration.UNTIL_YOUR_NEXT_TURN, null
                ).asArtifactCreature()),
                "+1: Until your next turn, up to one target noncreature artifact becomes an artifact creature with power and toughness each equal to its mana value.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentNotPredicate(new PermanentIsCreaturePredicate())
                        )),
                        "Target must be a noncreature artifact"
                ),
                +1,
                null,
                null,
                List.of(),
                0,
                1
        ));

        CardTypePredicate artifact = new CardTypePredicate(CardType.ARTIFACT);
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(
                        ChooseCardEffect.upTo(Subjects.allOf(
                                        Subjects.cardsOutsideTheGame(Subjects.you(), artifact),
                                        Subjects.faceUpExiledCards(Subjects.you(), artifact)), 1,
                                "an artifact card you own from outside the game or in exile").revealing(),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE))),
                "−2: You may reveal an artifact card you own from outside the game or choose a face-up artifact card you own in exile. Put that card into your hand."
        ));
    }
}
