package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;

@CardRegistration(set = "FUT", collectorNumber = "156")
@CardRegistration(set = "TSR", collectorNumber = "253")
public class GlitteringWish extends Card {

    public GlitteringWish() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsOutsideTheGame(Subjects.you(), new CardIsMulticoloredPredicate()), 1,
                "a multicolored card you own from outside the game").revealing());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new ExileSpellEffect());
    }
}
