package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SLD", collectorNumber = "2197")
public class EllieBrickMaster extends Card {

    public EllieBrickMaster() {
        CreateTokenEffect cordycepsInfected =
                CreateTokenEffect.creature("Cordyceps Infected", 1, 1, CardColor.BLACK,
                        CardSubtype.FUNGUS, CardSubtype.ZOMBIE)
                        .tappedAndAttacking();
        addTrigger(Triggers.playerAttacksOneOfYourOpponents(),
                cordycepsInfected.forController(Subjects.triggeringPlayer()).attacking(Subjects.defendingPlayer()));
    }
}
