package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.ControllerCycledCardNamedAtLeastThisGame;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleSelfFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "IKO", collectorNumber = "141")
public class YidaroWanderingMonster extends Card {

    private static final String NAME = "Yidaro, Wandering Monster";

    public YidaroWanderingMonster() {
        ControllerCycledCardNamedAtLeastThisGame threshold =
                new ControllerCycledCardNamedAtLeastThisGame(4, NAME);
        addTrigger(Triggers.youCycleThisCard(),
                new ConditionalEffect(threshold, new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())),
                new ConditionalEffect(new NotCondition(threshold),
                        new ShuffleSelfFromGraveyardIntoLibraryEffect()));
        addCycling("{1}{R}");
    }
}
