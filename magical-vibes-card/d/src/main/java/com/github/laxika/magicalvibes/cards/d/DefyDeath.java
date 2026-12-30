package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "AVR", collectorNumber = "16")
@CardRegistration(set = "FDC", collectorNumber = "25")
public class DefyDeath extends Card {

    public DefyDeath() {
        // Return target creature card from your graveyard to the battlefield.
        // If it's an Angel, put two +1/+1 counters on it.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
        addSpellEffect(new PutCountersEffect(Subjects.returned(), CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2),
                new PermanentHasSubtypePredicate(CardSubtype.ANGEL)));
    }
}
