package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;

@CardRegistration(set = "DSC", collectorNumber = "350")
public class OnlyIKnowWhatAwaits extends Card {

    public OnlyIKnowWhatAwaits() {
        addSpellEffect(ChooseCardEffect.upToOneOfEach(Subjects.cardsInYourHand(new CardIsPermanentPredicate()),
                        ofType(CardType.ARTIFACT, "an artifact"),
                        ofType(CardType.BATTLE, "a battle"),
                        ofType(CardType.CREATURE, "a creature"),
                        ofType(CardType.ENCHANTMENT, "an enchantment"),
                        ofType(CardType.KINDRED, "a kindred"),
                        ofType(CardType.LAND, "a land"),
                        ofType(CardType.PLANESWALKER, "a planeswalker"))
                .offeringEachOnce().pickingInHand());
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }

    /** A card of {@code type}, offered while it is a card type among permanents your opponents control. */
    private static ChooseCardEffect.Each ofType(CardType type, String what) {
        return new ChooseCardEffect.Each(new CardTypePredicate(type),
                what + " permanent card from your hand to put onto the battlefield")
                .when(Conditions.anOpponent(new ControlsPermanent(new PermanentHasCardTypePredicate(type))));
    }
}
