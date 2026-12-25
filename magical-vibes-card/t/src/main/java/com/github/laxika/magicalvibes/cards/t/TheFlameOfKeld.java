package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.Set;

/**
 * The Flame of Keld — {1}{R} Enchantment — Saga
 *
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Discard your hand.
 * II — Draw two cards.
 * III — If a red source you control would deal damage to a permanent or player this turn,
 *        it deals that much damage plus 2 to that permanent or player instead.
 */
@CardRegistration(set = "DOM", collectorNumber = "123")
public class TheFlameOfKeld extends Card {

    public TheFlameOfKeld() {
        // Chapter I: Discard your hand
        addTrigger(Triggers.chapter(1), new DiscardHandEffect());

        // Chapter II: Draw two cards
        addTrigger(Triggers.chapter(2), new DrawCardEffect(2));

        // Chapter III: Red sources you control deal +2 damage this turn
        addTrigger(Triggers.chapter(3), GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(2)
                        .fromSources(new PermanentColorInPredicate(Set.of(CardColor.RED))).toAnyPermanentOrPlayer()));
    }
}
