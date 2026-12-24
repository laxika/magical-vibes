package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MIR", collectorNumber = "230")
public class MtendaLion extends Card {

    public MtendaLion() {
        // Whenever this creature attacks, defending player may pay {U}. If that player does,
        // prevent all combat damage that would be dealt by this creature this turn.
        addTrigger(Triggers.attacks(), UnlessPaysEffect.mayPay(Subjects.defendingPlayer(), "{U}", PreventDamageEffect.dealtBy(Subjects.source()).combatOnly())
                .withPrompt("pay {U} to prevent all combat damage this creature would deal this turn"));
    }
}
