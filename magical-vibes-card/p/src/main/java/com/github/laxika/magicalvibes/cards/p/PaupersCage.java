package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MIR", collectorNumber = "314")
public class PaupersCage extends Card {

    public PaupersCage() {
        // "At the beginning of each opponent's upkeep, if that player has two or fewer cards in
        // hand, this artifact deals 2 damage to that player."
        addTrigger(Triggers.upkeep(ActivePlayer.OPPONENT),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.activePlayer(Conditions.cardsInHandAtMost(2))),
                DealDamageEffect.to(Subjects.triggeringPlayer(), 2));
    }
}
