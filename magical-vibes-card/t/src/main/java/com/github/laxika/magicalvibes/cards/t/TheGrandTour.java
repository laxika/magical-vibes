package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "MB1", collectorNumber = "30")
public class TheGrandTour extends Card {

    public TheGrandTour() {
        // Exile target permanent, then put it into its owner's hand. That player discards that card, then puts it on
        // top of their library. Then they put it onto the battlefield.
        target(TargetFilters.permanent())
                .addSpellEffect(new ExileTargetPermanentEffect())
                .addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)))
                .addSpellEffect(new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.RETURN)))
                .addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.DISCARD)))
                .addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.PUT_INTO_LIBRARY)));
    }
}
