package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TMT", collectorNumber = "73")
@CardRegistration(set = "TMT", collectorNumber = "268")
@CardRegistration(set = "TMT", collectorNumber = "320")
public class SharkShredderKillerClone extends Card {

    public SharkShredderKillerClone() {
        addSneak("{3}{B}{B}");
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)).underControlOf(Subjects.you())
                        .enteringTapped().attacking(AttackTargetRestriction.player(Subjects.triggeringPlayer())));
    }
}
