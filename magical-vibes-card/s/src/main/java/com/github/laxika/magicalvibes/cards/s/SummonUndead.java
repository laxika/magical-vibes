package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "HBG", collectorNumber = "170")
public class SummonUndead extends Card {

    public SummonUndead() {
        // You may mill three cards. Then return a creature card from your graveyard to the battlefield.
        addSpellEffect(new MayEffect(new MillEffect(3, Subjects.you()), "Mill three cards?"));
        addSpellEffect(PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                "a creature card"));
    }
}
