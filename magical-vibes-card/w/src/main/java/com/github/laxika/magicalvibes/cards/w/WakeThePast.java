package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "PIP", collectorNumber = "221")
@CardRegistration(set = "PIP", collectorNumber = "479")
@CardRegistration(set = "PIP", collectorNumber = "749")
@CardRegistration(set = "PIP", collectorNumber = "1007")
@CardRegistration(set = "C21", collectorNumber = "75")
@CardRegistration(set = "EOC", collectorNumber = "128")
public class WakeThePast extends Card {

    public WakeThePast() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardTypePredicate(CardType.ARTIFACT)));
        addSpellEffect(new GrantKeywordEffect(
                Keyword.HASTE,
                Subjects.returnedThisResolution(),
                Duration.UNTIL_END_OF_TURN));
    }
}
