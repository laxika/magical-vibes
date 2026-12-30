package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingPermanentsDoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "7")
@CardRegistration(set = "SLD", collectorNumber = "420")
public class HokoriDustDrinker extends Card {

    public HokoriDustDrinker() {
        // Lands don't untap during their controllers' untap steps.
        addStaticEffect(new MatchingPermanentsDoesntUntapEffect(new PermanentIsLandPredicate()));

        // At the beginning of each player's upkeep, that player untaps a land they control.
        // Only a tapped land can be untapped (CR 701.26b), so no other may be chosen (CR 608.2d).
        addTrigger(Triggers.upkeep(ActivePlayer.ANY), SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.activePlayer(),
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsLandPredicate(), new PermanentIsTappedPredicate()))),
                        "a tapped land you control to untap").chosenBy(Subjects.activePlayer()),
                new UntapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
