package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedCreateTokenAtNextUpkeepEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "230")
@CardRegistration(set = "ME3", collectorNumber = "151")
public class HazezonTamar extends Card {

    public HazezonTamar() {
        PermanentCount landsYouControl = new PermanentCount(
                new PermanentIsLandPredicate(), CountScope.CONTROLLER);
        CreateTokenEffect sandWarrior =
                CreateTokenEffect.creature("Sand Warrior", 1, 1, List.of(CardColor.RED, CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.SAND, CardSubtype.WARRIOR)
                        .withAmount(landsYouControl);

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new RegisterDelayedCreateTokenAtNextUpkeepEffect(sandWarrior));
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), ExileTargetPermanentEffect.all(
                new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.SAND),
                        new PermanentHasSubtypePredicate(CardSubtype.WARRIOR)))));
    }
}
