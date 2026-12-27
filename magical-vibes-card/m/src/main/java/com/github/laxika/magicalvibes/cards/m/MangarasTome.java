package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "309")
public class MangarasTome extends Card {

    public MangarasTome() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(new Fixed(5), null, LibrarySearchDestination.KEEP_IN_LIBRARY)
                        .withoutShuffle(),
                ExileCardsEffect.cardsWithSource(Subjects.foundThisWay())
                        .exiledFaceDown(ExileCardsEffect.FaceDown.SHUFFLED_PILE),
                new ShuffleLibraryEffect(false));
        addActivatedAbility(new ActivatedAbility(false, "{2}",
                List.of(RegisterNextDrawReplacementEffect.of(
                        new PutCardsIntoHandEffect(Subjects.topOf(Subjects.exiledWithSource())))),
                "{2}: The next time you would draw a card this turn, instead put the top card of the "
                        + "exiled pile into its owner's hand."));
    }
}
