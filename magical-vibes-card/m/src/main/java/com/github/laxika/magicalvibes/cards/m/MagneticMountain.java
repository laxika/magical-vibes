package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingPermanentsDoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "4ED", collectorNumber = "209")
@CardRegistration(set = "SUM", collectorNumber = "163")
@CardRegistration(set = "3ED", collectorNumber = "163")
@CardRegistration(set = "ARN", collectorNumber = "41")
public class MagneticMountain extends Card {

    public MagneticMountain() {
        PermanentPredicate blueCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentColorInPredicate(Set.of(CardColor.BLUE))));

        // Blue creatures don't untap during their controllers' untap steps.
        addStaticEffect(new MatchingPermanentsDoesntUntapEffect(blueCreature));

        // At the beginning of each player's upkeep, that player may choose any number of tapped
        // blue creatures they control and pay {4} for each creature chosen this way. If the player
        // does, untap those creatures.
        addTrigger(Triggers.upkeep(ActivePlayer.ANY), SequenceEffect.of(
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.activePlayer(),
                                new PermanentAllOfPredicate(List.of(blueCreature, new PermanentIsTappedPredicate()))),
                        "any number of tapped blue creatures you control to untap")
                        .chosenBy(Subjects.activePlayer()).payingForEach(new PayManaCost("{4}")),
                new UntapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
