package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardsPredicate;

@CardRegistration(set = "HBG", collectorNumber = "48")
public class StrokeOfLuck extends Card {

    public StrokeOfLuck() {
        CardPredicate sameName = new CardSharesNameWithCardsPredicate(Subjects.cardsThisWay(StepKind.CHOOSE));

        addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()));
        addSpellEffect(ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                .pickingInSearchWindow("Choose one of these cards. Put all cards with the same name into your hand. Put "
                        + "the rest on the bottom of your library in a random order."));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.LOOK, sameName)));
        addSpellEffect(new LoseLifeEffect(new AmountThisWay(StepKind.RETURN), Subjects.you()));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(
                Subjects.cardsThisWay(StepKind.LOOK, new CardNotPredicate(sameName))));
    }
}
