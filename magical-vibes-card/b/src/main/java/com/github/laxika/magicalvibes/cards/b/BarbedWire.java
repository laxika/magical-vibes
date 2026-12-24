package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "287")
public class BarbedWire extends Card {

    public BarbedWire() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                DealDamageEffect.to(Subjects.triggeringPlayer(), 1));
        addActivatedAbility(new ActivatedAbility(false, "{2}",
                List.of(PreventDamageEffect.dealtBy(Subjects.source()).preventingNextInTotal(new Fixed(1))),
                "{2}: Prevent the next 1 damage that would be dealt by this artifact this turn."));
    }
}
