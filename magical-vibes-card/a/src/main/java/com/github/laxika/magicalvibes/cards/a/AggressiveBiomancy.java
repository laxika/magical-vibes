package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "M3C", collectorNumber = "69")
@CardRegistration(set = "M3C", collectorNumber = "121")
public class AggressiveBiomancy extends Card {

    public AggressiveBiomancy() {
        var fightEffect = FightEffect.fightsTarget(Subjects.triggeringOrSource());
        var copyEffect = CreateTokenCopyOfTargetPermanentEffect.ofTarget().withAmount(new XValue())
                .except(CopyExceptions.withAbilities(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), fightEffect)));

        target(TargetFilters.creatureYouControl()).addSpellEffect(copyEffect);
        target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), fightEffect);
    }
}
