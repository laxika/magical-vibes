package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "BNG", collectorNumber = "69")
@CardRegistration(set = "ZNC", collectorNumber = "42")
public class FatedReturn extends Card {

    public FatedReturn() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.returned(), Duration.PERMANENT));
        addSpellEffect(new ConditionalEffect(new ControllerTurn(), new ScryEffect(2)));
    }
}
