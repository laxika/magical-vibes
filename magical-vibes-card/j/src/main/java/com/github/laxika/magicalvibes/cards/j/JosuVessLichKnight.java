package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DOM", collectorNumber = "95")
@CardRegistration(set = "MOC", collectorNumber = "253")
@CardRegistration(set = "DMC", collectorNumber = "113")
@CardRegistration(set = "SCD", collectorNumber = "82")
@CardRegistration(set = "FDC", collectorNumber = "107")
public class JosuVessLichKnight extends Card {

    public JosuVessLichKnight() {
        addStaticEffect(new KickerEffect("{5}{B}"));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new Kicked()),
                CreateTokenEffect.creature("Zombie Knight", 2, 2, CardColor.BLACK,
                        CardSubtype.ZOMBIE, CardSubtype.KNIGHT)
                        .withAmount(8).withKeywords(Keyword.MENACE));
    }
}
