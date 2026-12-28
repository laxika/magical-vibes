package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "HOB", collectorNumber = "137")
@CardRegistration(set = "HOC", collectorNumber = "137")
public class ThroughTheForestGate extends Card {

    public ThroughTheForestGate() {
        addSpellEffect(LookAtTopCardsEffect.putAnyNumberMatchingOntoBattlefieldTappedThenShuffle(
                new Fixed(20), new CardTypePredicate(CardType.LAND)));
        addSpellEffect(new GainLifeEffect(8));
    }
}
