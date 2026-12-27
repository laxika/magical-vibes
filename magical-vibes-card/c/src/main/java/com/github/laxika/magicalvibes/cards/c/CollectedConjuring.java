package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MH1", collectorNumber = "196")
@CardRegistration(set = "HA4", collectorNumber = "19")
public class CollectedConjuring extends Card {

    public CollectedConjuring() {
        addSpellEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), 6));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.upTo(2, Subjects.cardsThisWay(StepKind.EXILE))
                .ofSpellsMatching(new CardTypePredicate(CardType.SORCERY))
                .eachWithManaValueAtMost(new Fixed(3)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
