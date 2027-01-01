package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "160")
@CardRegistration(set = "ELD", collectorNumber = "369")
@CardRegistration(set = "SOC", collectorNumber = "269")
@CardRegistration(set = "SLD", collectorNumber = "93")
@CardRegistration(set = "MOC", collectorNumber = "299")
@CardRegistration(set = "LTC", collectorNumber = "246")
@CardRegistration(set = "BLC", collectorNumber = "83")
@CardRegistration(set = "BLC", collectorNumber = "221")
public class GildedGoose extends Card {

    public GildedGoose() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), foodToken());

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{G}",
                List.of(foodToken()),
                "{1}{G}, {T}: Create a Food token."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new SacrificePermanentCost(
                                new PermanentHasSubtypePredicate(CardSubtype.FOOD),
                                "Sacrifice a Food"),
                        new AwardAnyColorManaEffect()),
                "{T}, Sacrifice a Food: Add one mana of any color."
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
                )
        ));
    }
}
