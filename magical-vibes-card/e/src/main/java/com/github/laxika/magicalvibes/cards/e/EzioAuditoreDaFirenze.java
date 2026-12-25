package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFreerunningToSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ACR", collectorNumber = "25")
@CardRegistration(set = "ACR", collectorNumber = "113")
@CardRegistration(set = "ACR", collectorNumber = "131")
public class EzioAuditoreDaFirenze extends Card {

    public EzioAuditoreDaFirenze() {
        addStaticEffect(new GrantFreerunningToSpellsEffect(
                "{B}{B}", new CardSubtypePredicate(CardSubtype.ASSASSIN)));

        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new ConditionalEffect(
                        Conditions.targetPlayer(Conditions.lifeAtMost(10)),
                        UnlessPaysEffect.youMayPay("{W}{U}{B}{R}{G}", new QueueReflexiveAbilityEffect(new ControllerLosesGameEffect(Subjects.triggeringPlayer())))
                                .withPrompt("Pay {W}{U}{B}{R}{G} to make that player lose the game?")));
    }
}
