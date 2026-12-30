package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LGN", collectorNumber = "79")
@CardRegistration(set = "2X2", collectorNumber = "86")
@CardRegistration(set = "ARC", collectorNumber = "23")
public class ScionOfDarkness extends Card {

    public ScionOfDarkness() {
        // The target is chosen as the trigger goes on the stack; "you may" is asked on resolution.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.targetCard(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)).underControlOf(Subjects.you()),
                        "Put target creature card from that player's graveyard onto the battlefield under your control?"));
        addCycling("{3}");
    }
}
