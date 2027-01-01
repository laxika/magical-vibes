package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "OHOP", collectorNumber = "13")
@CardRegistration(set = "OPCA", collectorNumber = "30")
public class Goldmeadow extends Card {

    public Goldmeadow() {
        CreateTokenEffect goats = CreateTokenEffect.creature("Goat", 0, 1, CardColor.WHITE, CardSubtype.GOAT)
                .withAmount(3);
        CreateTokenEffect landfall = goats.forController(Subjects.controllerOf(Subjects.triggering()));
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL), landfall);
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.OPPONENT_CONTROLS), landfall);

        addTrigger(Triggers.chaosEnsues(), CreateTokenEffect.creature("Goat", 0, 1, CardColor.WHITE, CardSubtype.GOAT));
    }
}
