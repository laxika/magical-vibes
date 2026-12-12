package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "82")
public class EssenceBurn extends Card {

    public EssenceBurn() {
        // Essence Burn deals 5 damage to target black or green creature or planeswalker.
        // If that permanent would die this turn, exile it instead.
        addSpellEffect(DealDamageEffect.toTargetCreatureOrPlaneswalker(5,
                        new PermanentColorInPredicate(Set.of(CardColor.BLACK, CardColor.GREEN)))
                .exilingIfItWouldDie());
    }
}
