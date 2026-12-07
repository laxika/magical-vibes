package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "PLS", collectorNumber = "49")
public class NoxiousVapors extends Card {

    public NoxiousVapors() {
        addSpellEffect(RevealCardsFromHandEffect.hand(Subjects.eachPlayer()));
        addSpellEffect(ChooseCardEffect.oneOfEach(Subjects.cardsInHands(Subjects.eachPlayer(), null),
                        color(CardColor.WHITE, "a white card to keep"),
                        color(CardColor.BLUE, "a blue card to keep"),
                        color(CardColor.BLACK, "a black card to keep"),
                        color(CardColor.RED, "a red card to keep"),
                        color(CardColor.GREEN, "a green card to keep"))
                .eachChooses(Subjects.eachPlayer())
                .offeringChosenAgain());
        addSpellEffect(new DiscardCardsEffect(Subjects.except(
                Subjects.cardsInHands(Subjects.eachPlayer(), new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                Subjects.cardsThisWay(StepKind.CHOOSE))));
    }

    private static ChooseCardEffect.Each color(CardColor color, String label) {
        return new ChooseCardEffect.Each(new CardColorPredicate(color), label);
    }
}
