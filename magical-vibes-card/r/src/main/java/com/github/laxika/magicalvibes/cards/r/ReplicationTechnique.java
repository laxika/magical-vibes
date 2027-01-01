package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DemonstrateEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOC", collectorNumber = "200")
@CardRegistration(set = "M3C", collectorNumber = "192")
@CardRegistration(set = "C21", collectorNumber = "31")
public class ReplicationTechnique extends Card {

    public ReplicationTechnique() {
        target(TargetFilters.permanentYouControl())
                .addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget());
        addTrigger(Triggers.youCastThisSpell(),
                new MayEffect(new DemonstrateEffect(), "Copy Replication Technique?"));
    }
}
