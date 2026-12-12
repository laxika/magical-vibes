package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;

/**
 * Improvised Act — the prepare spell of Pompous Battlemage // Improvised Act (FRA 90).
 * <p>
 * Sorcery: You may discard a card. If you do, draw a card.
 * <p>
 * Not independently registered: its oracle data is registered for the class name "ImprovisedAct" when
 * Pompous Battlemage (FRA 90) loads (see {@code PompousBattlemageImprovisedAct#getBackFaceClassName}).
 */
public class ImprovisedAct extends Card {

    public ImprovisedAct() {
        addSpellEffect(UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1)));
    }
}
