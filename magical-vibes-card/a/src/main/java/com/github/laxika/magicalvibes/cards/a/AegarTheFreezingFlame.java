package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.GiantWizardOrSpellDealtDamageToTargetThisTurn;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "200")
@CardRegistration(set = "KHM", collectorNumber = "321")
@CardRegistration(set = "MUL", collectorNumber = "31")
@CardRegistration(set = "MUL", collectorNumber = "96")
@CardRegistration(set = "MUL", collectorNumber = "161")
public class AegarTheFreezingFlame extends Card {

    public AegarTheFreezingFlame() {
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY)
                        .to(Recipient.permanent(ObjectRelation.OPPONENT_CONTROLS, Triggers.CREATURE_OR_PLANESWALKER))
                        .byOneOrMore().withExcessDamageOnly(),
                TriggerOptions.DEFAULT.withInterveningIf(new GiantWizardOrSpellDealtDamageToTargetThisTurn()),
                new DrawCardEffect());
    }
}
