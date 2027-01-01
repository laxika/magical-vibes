package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AFR", collectorNumber = "138")
public class DelinaWildMage extends Card {

    public DelinaWildMage() {
        CreateTokenCopyOfTargetPermanentEffect tokenCopy =
                CreateTokenCopyOfTargetPermanentEffect.ofTarget().except(CopyExceptions.notLegendary()
                        .alsoWithAbilities(new TriggeredAbility(Triggers.endOfCombat(), new ExileTargetPermanentEffect(Subjects.source()))))
                        .tappedAndAttacking();
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.attacks(),
                        RollD20Effect.withRepeatOnHighBranch(tokenCopy, tokenCopy, 14));
    }
}
