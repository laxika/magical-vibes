package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RollTwoDiceChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "AFC", collectorNumber = "24")
public class GraveEndeavor extends Card {

    public GraveEndeavor() {
        addSpellEffect(new RollTwoDiceChooseOneEffect(10));
        addSpellEffect(ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                "a creature card to return to the battlefield"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
        addSpellEffect(new LoseLifeEffect(new EventValue(), Subjects.eachOpponent()));
        addSpellEffect(new GainLifeEffect(new EventValue()));
    }
}
