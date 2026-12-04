package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.ColorSpentToCast;
import com.github.laxika.magicalvibes.model.condition.SourceIsCreature;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "58")
public class MythosOfIlluna extends Card {

    public MythosOfIlluna() {
        FightEffect fightEffect = FightEffect.fightsTarget(Subjects.triggeringOrSource());
        TriggerOptions ifCreature = TriggerOptions.DEFAULT.withInterveningIf(new SourceIsCreature());
        CreateTokenCopyOfTargetPermanentEffect enhancedCopy =
                CreateTokenCopyOfTargetPermanentEffect.withAdditionalEffects(
                        false, List.of(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), ifCreature,
                                fightEffect)));

        target(TargetFilters.permanent()).addSpellEffect(new ConditionalReplacementEffect(
                new AllConditions(List.of(
                        new ColorSpentToCast(ManaColor.RED),
                        new ColorSpentToCast(ManaColor.GREEN))),
                new CreateTokenCopyOfTargetPermanentEffect(), enhancedCopy));
        target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), ifCreature, fightEffect);
    }
}
