package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToNextMatchingSpellEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "FUT", collectorNumber = "16")
@CardRegistration(set = "TLE", collectorNumber = "6")
public class ScoutsWarning extends Card {

    public ScoutsWarning() {
        addSpellEffect(GrantFlashToNextMatchingSpellEffect.nextCardPlayed(new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(new DrawCardEffect(1));
    }
}
