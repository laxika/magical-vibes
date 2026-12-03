package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import java.util.List;

@CardRegistration(set = "4ED", collectorNumber = "100")
@CardRegistration(set = "TSB", collectorNumber = "31")
@CardRegistration(set = "ARN", collectorNumber = "21")
public class Sindbad extends Card {

    public Sindbad() {
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(new DrawCardEffect(1),
                        RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.DRAW)),
                        new DiscardCardsEffect(Subjects.revealedThisWay(
                                new CardNotPredicate(new CardTypePredicate(CardType.LAND))))),
                "{T}: Draw a card and reveal it. If it isn't a land card, discard it."));
    }
}
