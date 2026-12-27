package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "INV", collectorNumber = "130")
@CardRegistration(set = "DDJ", collectorNumber = "76")
public class TwilightsCall extends Card {

    public TwilightsCall() {
        addCastingOption(new FlashSurchargeCast(2));
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromGraveyardsOf(Subjects.eachPlayer(),
                new CardTypePredicate(CardType.CREATURE)));
    }
}
