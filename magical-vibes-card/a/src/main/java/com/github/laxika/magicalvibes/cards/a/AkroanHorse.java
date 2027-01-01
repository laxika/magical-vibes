package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentGainsControlOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "THS", collectorNumber = "210")
@CardRegistration(set = "C16", collectorNumber = "241")
public class AkroanHorse extends Card {

    public AkroanHorse() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOpponentGainsControlOfSourceEffect());
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER)
                        .forController(Subjects.eachOpponent()));
    }
}
