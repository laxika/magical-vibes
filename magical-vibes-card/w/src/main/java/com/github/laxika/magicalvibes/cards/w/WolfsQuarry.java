package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "184")
public class WolfsQuarry extends Card {

    private static final CreateTokenEffect FOOD_TOKEN = CreateTokenEffect.artifact("Food", CardSubtype.FOOD)
            .withActivatedAbilities(List.of(new ActivatedAbility(
                    true,
                    "{2}",
                    List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
                    "{2}, {T}, Sacrifice this token: You gain 3 life."
            )));

    public WolfsQuarry() {
        addSpellEffect(CreateTokenEffect.creature("Boar", 1, 1, CardColor.GREEN, CardSubtype.BOAR).withAmount(3)
                .withAbilities(List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), FOOD_TOKEN))));
    }
}
