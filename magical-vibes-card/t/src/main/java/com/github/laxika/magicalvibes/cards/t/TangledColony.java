package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToSourceThisTurn;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "113")
@CardRegistration(set = "WOE", collectorNumber = "344")
public class TangledColony extends Card {

    public TangledColony() {
        addStaticEffect(new CantBlockEffect());
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Rat", 1, 1, CardColor.BLACK, CardSubtype.RAT)
                        .withAmount(new DamageDealtToSourceThisTurn())
                        .withAbilities(List.of(StaticAbility.of(new CantBlockEffect()))));
    }
}
