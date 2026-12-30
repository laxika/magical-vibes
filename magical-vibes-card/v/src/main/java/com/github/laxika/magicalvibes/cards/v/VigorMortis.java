package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RAV", collectorNumber = "111")
@CardRegistration(set = "DDJ", collectorNumber = "74")
@CardRegistration(set = "GK1", collectorNumber = "54")
public class VigorMortis extends Card {

    public VigorMortis() {
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.spentToCast(ManaColor.GREEN),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)).withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1)));
    }
}
