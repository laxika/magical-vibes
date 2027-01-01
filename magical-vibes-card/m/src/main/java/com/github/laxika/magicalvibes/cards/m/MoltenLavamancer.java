package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSC", collectorNumber = "699")
public class MoltenLavamancer extends Card {

    public MoltenLavamancer() {
        addTrigger(Triggers.sourceYouControlDealsNoncombatDamageToOpponent(),
                TriggerOptions.DEFAULT.withEventCondition(new ControllerTurn()).withLimit(TriggerLimit.ONCE_EACH_TURN),
                CreateTokenEffect.creature("Elemental", 1, 1, CardColor.RED, CardSubtype.ELEMENTAL));
    }
}
