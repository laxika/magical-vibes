package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithCardsPredicate;

import java.util.List;

import static com.github.laxika.magicalvibes.model.effect.Subjects.cardsThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringCards;
import static com.github.laxika.magicalvibes.model.effect.Subjects.you;

@CardRegistration(set = "IKO", collectorNumber = "139")
public class UnpredictableCyclone extends Card {

    public UnpredictableCyclone() {
        CardPredicate sharesATypeWithCycledCard = new CardSharesCardTypeWithCardsPredicate(triggeringCards());
        addStaticEffect(DrawReplacementEffect.instead(
                        new ExileCardsFromTopUntilEffect(you(), sharesATypeWithCycledCard),
                        CastCardEffect.of(cardsThisWay(StepKind.EXILE), sharesATypeWithCycledCard)
                                .withoutPayingItsManaCost(),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(cardsThisWay(StepKind.EXILE)))
                .ofDrawsCausedByCycling(new CardAllOfPredicate(List.of(
                        ExileCardsFromTopUntilEffect.NONLAND, new CardNotPredicate(new CardIsSelfPredicate())))));
        addCycling("{2}");
    }
}
