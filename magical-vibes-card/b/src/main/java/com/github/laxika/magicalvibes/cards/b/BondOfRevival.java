package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WAR", collectorNumber = "80")
public class BondOfRevival extends Card {

    public BondOfRevival() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.UNTIL_YOUR_NEXT_TURN));
    }
}
