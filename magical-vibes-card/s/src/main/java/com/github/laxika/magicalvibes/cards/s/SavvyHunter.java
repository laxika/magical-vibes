package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "200")
@CardRegistration(set = "LTC", collectorNumber = "271")
public class SavvyHunter extends Card {

    public SavvyHunter() {
        CreateTokenEffect foodToken = foodToken();
        addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE, foodToken);

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        SacrificePermanentCost.of(2,
                                new PermanentHasSubtypePredicate(CardSubtype.FOOD)),
                        new DrawCardEffect(1)),
                "Sacrifice two Foods: Draw a card."
        ));
    }

    private static CreateTokenEffect foodToken() {
        return CreateTokenEffect.artifact("Food", CardSubtype.FOOD)
                .withActivatedAbilities(List.of(
                new ActivatedAbility(
                        true,
                        "{2}",
                        List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
                        "{2}, {T}, Sacrifice this token: You gain 3 life."
                )));
    }
}
