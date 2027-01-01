package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentGainsControlOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SLD", collectorNumber = "2202")
public class AbbyMercilessSoldier extends Card {

    public AbbyMercilessSoldier() {
        addTrigger(Triggers.youCastThisSpell(),
                CreateTokenEffect.creature("Cordyceps Infected", 1, 1, CardColor.BLACK,
                        CardSubtype.FUNGUS, CardSubtype.ZOMBIE)
                        .withAmount(new ManaSpentToCast()));
        addStaticEffect(new ChooseOpponentGainsControlOfSourceEffect());
    }
}
