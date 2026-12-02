package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import java.util.List;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "UDS", collectorNumber = "28")
public class BrineSeer extends Card {

    public BrineSeer() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{U}",
                List.of(
                        ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.BLUE)), Integer.MAX_VALUE,
                                "blue cards to reveal from your hand"),
                        RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                        UnlessPaysEffect.counterUnlessPays(new AmountThisWay(StepKind.REVEAL))),
                "{2}{U}, {T}: Reveal any number of blue cards in your hand. Counter target spell unless its controller pays {1} for each card revealed this way."));
    }
}
