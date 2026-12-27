package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HBG", collectorNumber = "207")
public class DruidOfTheEmeraldGrove extends Card {

    public DruidOfTheEmeraldGrove() {
        CardSubject found = Subjects.foundThisWay();
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        CardEffect shuffle = new ShuffleLibraryEffect(Subjects.you());
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new SearchLibraryEffect(new Fixed(2), CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.REVEAL_ONLY).withoutShuffle(),
                new RollD20Effect(
                        SequenceEffect.of(new PutCardsIntoHandEffect(found), shuffle),
                        // The other leaves first: a chosen land that can't enter stays in the library.
                        SequenceEffect.of(
                                ChooseCardEffect.exactly(found, 1, "a card to put onto the battlefield tapped"),
                                new PutCardsIntoHandEffect(Subjects.except(found, chosen)),
                                new PutCardsOntoBattlefieldEffect(chosen, true),
                                shuffle),
                        SequenceEffect.of(new PutCardsOntoBattlefieldEffect(found, true), shuffle))));
    }
}
