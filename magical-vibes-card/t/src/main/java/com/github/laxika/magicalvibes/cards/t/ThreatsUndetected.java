package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "DMU", collectorNumber = "185")
public class ThreatsUndetected extends Card {

    public ThreatsUndetected() {
        addSpellEffect(new SearchLibraryEffect(new Fixed(4), new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.REVEAL_ONLY).withDifferentPowers().withoutShuffle());
        addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL), ChoosePlayerEffect.opponent()));
        addSpellEffect(ChooseCardEffect.announced(Subjects.revealedThisWay(), 2,
                        "two of the revealed cards to shuffle into the library; the rest go to the hand")
                .by(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoHandEffect(
                Subjects.except(Subjects.revealedThisWay(), Subjects.cardsThisWay(StepKind.CHOOSE))));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
