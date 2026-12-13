package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "230")
public class GideonTheOathless extends Card {

    public GideonTheOathless() {
        // Ward—Discard a card.
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessDiscards());

        // Whenever a creature an opponent controls enters, Gideon deals 1 damage to that player.
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.OPPONENT_CONTROLS),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 1));

        // Whenever an opponent activates a loyalty ability, Gideon deals 1 damage to that player.
        addTrigger(Triggers.opponentActivatesAbility().withKind(AbilityTrigger.AbilityKind.LOYALTY),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 1));
    }
}
