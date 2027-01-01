package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "A25", collectorNumber = "70")
@CardRegistration(set = "C14", collectorNumber = "16")
@CardRegistration(set = "C21", collectorNumber = "127")
public class ReefWorm extends Card {

    public ReefWorm() {
        // When Reef Worm dies, create a 3/3 blue Fish token.
        // It has "When this token dies, create a 6/6 blue Whale token."
        // That token has "When this token dies, create a 9/9 blue Kraken token."
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Fish", 3, 3, CardColor.BLUE, CardSubtype.FISH)
                        .withAbilities(List.of(
                        new TriggeredAbility(Triggers.dies(ObjectRelation.THIS),
                                CreateTokenEffect.creature("Whale", 6, 6, CardColor.BLUE, CardSubtype.WHALE)
                                        .withAbilities(List.of(
                                new TriggeredAbility(Triggers.dies(ObjectRelation.THIS),
                                        CreateTokenEffect.creature("Kraken", 9, 9, CardColor.BLUE, CardSubtype.KRAKEN))))))));
    }
}
