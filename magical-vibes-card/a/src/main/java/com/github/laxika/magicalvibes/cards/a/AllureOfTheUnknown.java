package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "THB", collectorNumber = "207")
@CardRegistration(set = "THB", collectorNumber = "332")
public class AllureOfTheUnknown extends Card {

    public AllureOfTheUnknown() {
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(6)));
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(ChooseCardEffect.oneOf(
                        Subjects.revealedThisWay(new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                        "a nonland card to exile")
                .by(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.revealedThisWay()));
        addSpellEffect(CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .withoutPayingItsManaCost()
                .castBy(Subjects.itsChooser()));
    }
}
