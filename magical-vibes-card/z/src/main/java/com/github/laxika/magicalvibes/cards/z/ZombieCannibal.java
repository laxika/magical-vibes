package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ODY", collectorNumber = "169")
public class ZombieCannibal extends Card {

    public ZombieCannibal() {
        // Whenever this creature deals combat damage to a player, you may exile target card from that
        // player's graveyard. The target is required, so it is chosen from the damaged player's graveyard
        // as the trigger goes on the stack; the "you may" is decided on resolution.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new MayEffect(ExileCardsEffect.cards(Subjects.targetCard(null,
                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)),
                        "Exile the chosen card from that player's graveyard?"));
    }
}
