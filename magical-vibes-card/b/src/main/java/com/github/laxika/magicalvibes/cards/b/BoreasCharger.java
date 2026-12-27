package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.PermanentSubjectCount;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMoreLandsThanControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C21", collectorNumber = "84")
@CardRegistration(set = "C18", collectorNumber = "1")
@CardRegistration(set = "VOC", collectorNumber = "79")
public class BoreasCharger extends Card {

    public BoreasCharger() {
        // Flying is loaded from Scryfall metadata.
        // With no such opponent the difference is none: the library is searched and shuffled all the same (its ruling).
        PermanentIsLandPredicate land = new PermanentIsLandPredicate();
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), SequenceEffect.of(
                new ChoosePlayerEffect(Subjects.matching(Subjects.eachOpponent(),
                        new PlayerControlsMoreLandsThanControllerPredicate()), "an opponent who controls more lands than you"),
                new SearchLibraryEffect(new Sum(
                        new PermanentSubjectCount(Subjects.controlledBy(Subjects.playersThisWay(StepKind.CHOOSE), land)),
                        new Scaled(new PermanentSubjectCount(Subjects.controlledBy(Subjects.you(), land)), -1)),
                        new CardSubtypePredicate(CardSubtype.PLAINS), LibrarySearchDestination.BATTLEFIELD_TAPPED)
                        .withOthersTo(LibrarySearchDestination.HAND)));
    }
}
