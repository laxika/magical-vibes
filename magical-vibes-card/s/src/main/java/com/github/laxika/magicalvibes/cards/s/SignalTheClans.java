package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "GTC", collectorNumber = "194")
public class SignalTheClans extends Card {

    public SignalTheClans() {
        addSpellEffect(new SearchLibraryEffect(new Fixed(3), new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.REVEAL_ONLY).withoutShuffle());
        addSpellEffect(new ConditionalEffect(AmountComparison.atLeast(AmountThisWay.revealedDifferentNames(), 3),
                SequenceEffect.of(
                        ChooseCardEffect.atRandom(Subjects.revealedThisWay(), "a revealed card"),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
