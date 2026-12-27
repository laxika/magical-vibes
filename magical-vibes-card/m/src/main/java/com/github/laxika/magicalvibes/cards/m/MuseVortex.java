package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "C21", collectorNumber = "28")
public class MuseVortex extends Card {

    public MuseVortex() {
        addSpellEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), new XValue()));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.EXILE))
                .ofSpellsMatching(CardPredicateUtils.instantOrSorcery())
                .eachWithManaValueAtMost(new XValue()));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(
                StepKind.EXILE, CardPredicateUtils.instantOrSorcery())));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
