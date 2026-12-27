package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "5DN", collectorNumber = "139")
@CardRegistration(set = "UMA", collectorNumber = "230")
public class MyrServitor extends Card {

    public MyrServitor() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceIsOnBattlefield()),
                PutCardsOntoBattlefieldEffect.allFromGraveyardsOf(Subjects.eachPlayer(),
                        new CardNamedPredicate("Myr Servitor")));
    }
}
