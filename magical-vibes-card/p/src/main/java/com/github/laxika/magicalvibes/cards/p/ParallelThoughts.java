package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SCG", collectorNumber = "44")
public class ParallelThoughts extends Card {

    public ParallelThoughts() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(new Fixed(7), null, LibrarySearchDestination.KEEP_IN_LIBRARY)
                        .withoutShuffle(),
                ExileCardsEffect.cardsWithSource(Subjects.foundThisWay())
                        .exiledFaceDown(ExileCardsEffect.FaceDown.SHUFFLED_PILE),
                new ShuffleLibraryEffect(false));
        addStaticEffect(DrawReplacementEffect.mayInstead(
                new PutCardsIntoHandEffect(Subjects.topOf(Subjects.exiledWithSource()))));
    }
}
