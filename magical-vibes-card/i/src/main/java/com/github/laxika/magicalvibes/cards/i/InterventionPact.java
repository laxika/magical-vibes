package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "FUT", collectorNumber = "8")
public class InterventionPact extends Card {

    public InterventionPact() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou().onlyNextTime().andThen(new GainLifeEffect(new EventValue())))
                .forEach(this::addSpellEffect);
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNext(Triggers.upkeep(ActivePlayer.YOU),
                UnlessPaysEffect.unlessYouPay("{1}{W}{W}", new ControllerLosesGameEffect())));
    }
}
