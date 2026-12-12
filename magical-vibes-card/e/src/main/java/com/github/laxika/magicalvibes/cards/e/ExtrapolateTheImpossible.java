package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FRA", collectorNumber = "55")
public class ExtrapolateTheImpossible extends Card {

    public ExtrapolateTheImpossible() {
        // You may reveal exactly two cards you own with different names from outside the game. An opponent chooses
        // one of them. You put that card into your hand. (The other card stays outside the game.)
        addSpellEffect(new MayEffect(SequenceEffect.of(
                ChooseCardEffect.exactly(Subjects.cardsOutsideTheGame(Subjects.you(), null), 2,
                        "two cards with different names to reveal").withDifferentNames().revealing(),
                ChoosePlayerEffect.opponent(),
                ChooseCardEffect.oneOf(Subjects.revealedThisWay(), "a revealed card for its owner's hand")
                        .by(Subjects.playersThisWay(StepKind.CHOOSE)),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE))),
                "Reveal two cards with different names from outside the game?"));
    }
}
