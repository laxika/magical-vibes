package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "145")
public class SyrCarahTheBold extends Card {

    public SyrCarahTheBold() {
        addTrigger(Triggers.dealsDamageToPlayer(), new ExileTopCardMayPlayThisTurnEffect(false));
        addTrigger(Triggers.instantOrSorceryYouControlDealsDamage().to(Recipient.player(DamagedPlayer.ANY)),
                new ExileTopCardMayPlayThisTurnEffect(false));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(DealDamageEffect.toAnyTarget(1)),
                "{T}: Syr Carah deals 1 damage to any target."
        ));
    }
}
