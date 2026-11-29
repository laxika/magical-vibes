package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "87")
@CardRegistration(set = "SPM", collectorNumber = "262")
@CardRegistration(set = "OM1", collectorNumber = "90")
public class ShadowOfTheGoblin extends Card {

    public ShadowOfTheGoblin() {
        // At the beginning of your first main phase, discard a card. If you do, draw a card.
        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU), SequenceEffect.of(new DiscardEffect(1, Subjects.you()),
                new ConditionalEffect(HappenedThisWay.discarded(), new DrawCardEffect(1))));

        // Whenever you play a land or cast a spell from anywhere other than your hand, this
        // enchantment deals 1 damage to each opponent.
        List<CardEffect> damage = List.of(
                DealDamageEffect.to(Subjects.eachOpponent(), 1));
        addTrigger(Triggers.youCastSpell().notCastFrom(Zone.HAND), damage.toArray(CardEffect[]::new));
        addTrigger(Triggers.youPlayLand().notPlayedFrom(Zone.HAND), damage.toArray(CardEffect[]::new));
    }
}
