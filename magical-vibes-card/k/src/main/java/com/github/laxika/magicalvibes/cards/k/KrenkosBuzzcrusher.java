package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerSearchesLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "136")
@CardRegistration(set = "MKM", collectorNumber = "405")
public class KrenkosBuzzcrusher extends Card {

    public KrenkosBuzzcrusher() {
        // When this creature enters, for each player, destroy up to one nonbasic land that player controls. For each
        // land destroyed this way, its controller may search their library for a basic land card, put it onto the
        // battlefield tapped, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.upToOneForEach(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(
                                new PermanentIsLandPredicate(),
                                new PermanentNotPredicate(new PermanentHasSupertypePredicate(CardSupertype.BASIC))))),
                        "up to one nonbasic land"),
                new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                EachPlayerSearchesLibraryEffect.maySearch(
                        Subjects.playersThisWay(StepKind.DESTROY),
                        CardPredicateUtils.basicLand(),
                        new AmountThisWay(StepKind.DESTROY).controlledByYou(),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED).oneSearchForEach());
    }
}
