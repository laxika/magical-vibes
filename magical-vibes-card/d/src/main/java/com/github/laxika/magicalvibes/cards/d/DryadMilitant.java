package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "RTR", collectorNumber = "214")
@CardRegistration(set = "GK1", collectorNumber = "111")
public class DryadMilitant extends Card {

    public DryadMilitant() {
        addStaticEffect(GraveyardExileReplacementEffect.cards(GraveyardExileReplacementEffect.Graveyards.ANY,
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY)))));
    }
}
