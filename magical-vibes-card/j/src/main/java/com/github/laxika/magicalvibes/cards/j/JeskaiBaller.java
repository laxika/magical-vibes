package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MB2", collectorNumber = "281")
@CardRegistration(set = "MB2", collectorNumber = "517")
public class JeskaiBaller extends Card {

    public JeskaiBaller() {
        addTrigger(Triggers.youCastThisSpell(),
                CreateTokenEffect.creature("Athlete", 1, 1, CardColor.WHITE, CardSubtype.ATHLETE));
    }
}
