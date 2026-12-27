package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AFC", collectorNumber = "47")
public class FeveredSuspicion extends Card {

    public FeveredSuspicion() {
        addSpellEffect(ExileCardsFromTopUntilEffect.untilNonland(Subjects.eachOpponent()));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.anyNumber(
                Subjects.cardsThisWay(StepKind.EXILE, ExileCardsFromTopUntilEffect.NONLAND)));
    }
}
