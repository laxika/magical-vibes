package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "23")
@CardRegistration(set = "SOC", collectorNumber = "73")
public class ChangingLoyalty extends Card {

    public ChangingLoyalty() {
        addCastingCost(new RepeatableAdditionalManaCost(List.of("{2}")));
        target(TargetFilters.creature());

        // When enchanted creature dies, return that card to the battlefield under your control.
        addTrigger(Triggers.dies(ObjectRelation.ENCHANTED),
                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()));

        addTrigger(Triggers.youCastThisSpell(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.additionalCostPaid("{2}")),
                new CopyTriggeringSpellEffect().permanentSpellCopiesAreTokens()
                        .withCopies(new RepeatedAdditionalCostCount("{2}")));
    }
}
