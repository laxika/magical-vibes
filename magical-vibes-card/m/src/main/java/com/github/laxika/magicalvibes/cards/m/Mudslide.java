package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingPermanentsDoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "204")
@CardRegistration(set = "ME2", collectorNumber = "136")
public class Mudslide extends Card {

    public Mudslide() {
        PermanentPredicate creatureWithoutFlying = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))));

        // Creatures without flying don't untap during their controllers' untap steps.
        addStaticEffect(new MatchingPermanentsDoesntUntapEffect(creatureWithoutFlying));

        // At the beginning of each player's upkeep, that player may choose any number of tapped
        // creatures without flying they control and pay {2} for each creature chosen this way.
        // If the player does, untap those creatures.
        addTrigger(Triggers.upkeep(ActivePlayer.ANY), SequenceEffect.of(
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.activePlayer(),
                                new PermanentAllOfPredicate(List.of(creatureWithoutFlying, new PermanentIsTappedPredicate()))),
                        "any number of tapped creatures without flying you control to untap")
                        .chosenBy(Subjects.activePlayer()).payingForEach(new PayManaCost("{2}")),
                new UntapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
