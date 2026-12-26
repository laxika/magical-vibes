package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentCantActivateAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HOU", collectorNumber = "8")
@CardRegistration(set = "AKR", collectorNumber = "13")
public class DesertsHold extends Card {

    public DesertsHold() {
        // Enchant creature
        target(TargetFilters.creature())
                // When this Aura enters, if you control a Desert or there is a Desert card in
                // your graveyard, you gain 3 life.
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        TriggerOptions.DEFAULT.withInterveningIf(
                                new AnyOf(List.of(
                                        new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.DESERT)),
                                        Conditions.cardsInGraveyardAtLeast(1,
                                                new CardSubtypePredicate(CardSubtype.DESERT))
                                ))),
                        new GainLifeEffect(3));

        // Enchanted creature can't attack or block, and its activated abilities can't be activated.
        addStaticEffect(new EnchantedCreatureCantAttackOrBlockEffect());
        addStaticEffect(EnchantedPermanentCantActivateAbilitiesEffect.includingManaAbilities());
    }
}
