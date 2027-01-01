package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * With two players, "the player to their left" is the other player, so each player chooses a creature they don't
 * control (required-by-multiplayer.md entry 16 has the direction).
 */
@CardRegistration(set = "WHO", collectorNumber = "572")
public class CaughtInAParallelUniverse extends Card {

    public CaughtInAParallelUniverse() {
        addTrigger(Triggers.encounterThis(),
                ChoosePermanentsEffect.eachChoosesOneTheyDontControl(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                        "a creature controlled by the player to your left"),
                CreateTokenCopyOfTargetPermanentEffect.of(Subjects.thisWay(StepKind.CHOOSE))
                        .except(CopyExceptions.withKeywords(Keyword.MENACE))
                        .forController(Subjects.itsChooser()));
    }
}
