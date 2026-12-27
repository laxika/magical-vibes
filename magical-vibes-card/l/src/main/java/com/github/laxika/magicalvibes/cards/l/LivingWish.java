package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "JUD", collectorNumber = "124")
@CardRegistration(set = "A25", collectorNumber = "179")
public class LivingWish extends Card {

    public LivingWish() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsOutsideTheGame(Subjects.you(), new CardAnyOfPredicate(
                List.of(new CardTypePredicate(CardType.CREATURE), new CardTypePredicate(CardType.LAND)))), 1,
                "a creature or land card you own from outside the game").revealing());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new ExileSpellEffect());
    }
}
