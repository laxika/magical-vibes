package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MH1", collectorNumber = "211")
public class ReapThePast extends Card {

    public ReapThePast() {
        addSpellEffect(PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                Subjects.cardsInYourGraveyard(null), new XValue(), "cards in your graveyard")));
        addSpellEffect(new ExileSpellEffect());
    }
}
