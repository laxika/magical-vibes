package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ZNR", collectorNumber = "177")
public class AdventureAwaits extends Card {

    public AdventureAwaits() {
        addSpellEffect(LookAtTopCardsEffect.mayRevealOneToHandRestOnBottomRandom(
                5, new CardTypePredicate(CardType.CREATURE)));
        // "If you didn't put a card into your hand this way": the look's CHOOSE step put none there.
        addSpellEffect(new ConditionalEffect(new NotCondition(new HappenedThisWay(StepKind.CHOOSE)), new DrawCardEffect()));
    }
}
