package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DSC", collectorNumber = "332")
public class DarkWingsBringYourDownfall extends Card {

    public DarkWingsBringYourDownfall() {
        addTrigger(new TriggerCondition(Triggers.youAttack(), AbilityZones.COMMAND), TriggerOptions.DEFAULT,
                CreateTokenEffect.creature("Demon", 5, 5, CardColor.BLACK, CardSubtype.DEMON)
                        .withKeywords(Keyword.FLYING).tappedAndAttacking());

        addTrigger(new TriggerCondition(Triggers.endStep(ActivePlayer.ANY), AbilityZones.COMMAND),
                TriggerOptions.DEFAULT.withInterveningIf(
                        AmountComparison.atLeast(new CreatureDeathsThisTurn(CountScope.CONTROLLER), 2)),
                new SacrificeSelfEffect());
    }
}
