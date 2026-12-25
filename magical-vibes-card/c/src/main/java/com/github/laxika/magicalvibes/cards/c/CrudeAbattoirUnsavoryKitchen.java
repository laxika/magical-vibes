package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCreatureCardInHandEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YDSK", collectorNumber = "13")
public class CrudeAbattoirUnsavoryKitchen extends Card {

    public CrudeAbattoirUnsavoryKitchen() {
        setRoomDoorManaCosts(List.of("{R}", "{2}{R}"));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Crude Abattoir", List.of())
                        .withManaCost("{R}"),
                new ChooseOneEffect.ChooseOneOption("Unsavory Kitchen", List.of())
                        .withManaCost("{2}{R}")
        )));

        target(TargetFilters.creature()).addTrigger(Triggers.doorUnlocked(0), DealDamageEffect.toTargetCreature(2));

        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.YOU_CONTROL)
                        .to(Recipient.permanent(ObjectRelation.ANY, Triggers.CREATURE)).withNoncombatDamageOnly(),
                TriggerOptions.DEFAULT.withEventCondition(new SourceRoomDoorUnlocked(1)),
                new PerpetuallyBoostCreatureCardInHandEffect(2, Set.of(Keyword.HASTE)));
    }
}
