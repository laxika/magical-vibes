package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.condition.TwoOrMoreSpellsCastLastTurn;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Werewolf Ransacker — back face of Afflicted Deserter.
 * 5/4 Werewolf.
 * Whenever this creature transforms into Werewolf Ransacker, you may destroy target artifact.
 * If that artifact is put into a graveyard this way, Werewolf Ransacker deals 3 damage to
 * that artifact's controller.
 * At the beginning of each upkeep, if a player cast two or more spells last turn,
 * transform Werewolf Ransacker.
 */
public class WerewolfRansacker extends Card {

    public WerewolfRansacker() {
        // Target filter for the transform trigger: target artifact
        // Whenever this creature transforms into Werewolf Ransacker, you may destroy target artifact.
        // If that artifact is put into a graveyard this way, deal 3 damage to that artifact's controller.
        target(TargetFilters.artifact())
                .addTrigger(Triggers.transformsToBackFace(ObjectRelation.THIS), new MayEffect(
                        SequenceEffect.of(
                                new DestroyTargetPermanentEffect(),
                                new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY),
                                        DealDamageEffect.to(Subjects.controllerOf(Subjects.target()), 3))),
                        "Destroy target artifact?"
                ));

        // At the beginning of each upkeep, if a player cast two or more spells last turn,
        // transform Werewolf Ransacker.
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(new TwoOrMoreSpellsCastLastTurn()),
                new TransformSelfEffect());
    }
}
