package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsInRevealedCards;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "EVE", collectorNumber = "72")
@CardRegistration(set = "FUT", collectorNumber = "149")
public class PhosphorescentFeast extends Card {

    public PhosphorescentFeast() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), Integer.MAX_VALUE,
                "cards to reveal from your hand"));
        addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new GainLifeEffect(
                new Scaled(new ColorManaSymbolsInRevealedCards(ManaColor.GREEN), 2)));
    }
}
