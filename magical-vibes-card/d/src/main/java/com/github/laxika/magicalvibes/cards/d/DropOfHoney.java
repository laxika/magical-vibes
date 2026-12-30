package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastPowerAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Drop of Honey — {G} Enchantment.
 * Destroys a creature with the least power during its controller's upkeep and sacrifices itself
 * when there are no creatures on the battlefield.
 */
@CardRegistration(set = "ME4", collectorNumber = "150")
@CardRegistration(set = "ARN", collectorNumber = "47")
public class DropOfHoney extends Card {

    public DropOfHoney() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                ChoosePermanentsEffect.eachChoosesOneOf(Subjects.you(),
                                Subjects.controlledBy(Subjects.eachPlayer(),
                                        new PermanentHasLeastPowerAmongAllCreaturesPredicate()),
                                "a creature with the least power to destroy")
                        .breakingTies().toDestroy(),
                new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE), true));

        addTrigger(Triggers.battlefieldHasAtMost(0, new PermanentIsCreaturePredicate()), new SacrificeSelfEffect());
    }
}
