package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.TargetPlayerLifeTotal;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSK", collectorNumber = "102")
public class GrievousWound extends Card {

    public GrievousWound() {
        setEnchantPlayer(true);
        addStaticEffect(new PlayersCantGainLifeEffect(Subjects.enchantedPlayer()));
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.ENCHANTED))
                        .byOneOrMore(),
                new LoseLifeEffect(new HalvedRoundedUp(new TargetPlayerLifeTotal()), Subjects.targetPlayer()));
    }
}
