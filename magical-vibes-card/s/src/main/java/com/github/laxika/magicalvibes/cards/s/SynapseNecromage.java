package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "125")
public class SynapseNecromage extends Card {

    public SynapseNecromage() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Fungus", 1, 1, CardColor.BLACK, CardSubtype.FUNGUS).withAmount(2)
                        .withAbilities(List.of(StaticAbility.of(new CantBlockEffect()))));
    }
}
