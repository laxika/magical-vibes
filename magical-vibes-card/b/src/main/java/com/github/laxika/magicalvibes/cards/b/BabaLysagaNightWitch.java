package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

import java.util.List;

@CardRegistration(set = "HBG", collectorNumber = "232")
public class BabaLysagaNightWitch extends Card {

    public BabaLysagaNightWitch() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.upTo(3, new PermanentTruePredicate()).trackingDistinctCardTypes(),
                        new ConditionalEffect(
                                Conditions.xAtLeast(3),
                                new LoseLifeEffect(3, Subjects.eachOpponent())),
                        new ConditionalEffect(Conditions.xAtLeast(3), new GainLifeEffect(3)),
                        new ConditionalEffect(Conditions.xAtLeast(3), new DrawCardEffect(3))),
                "{T}, Sacrifice up to three permanents: If there were three or more card types among "
                        + "the sacrificed permanents, each opponent loses 3 life, you gain 3 life, and you "
                        + "draw three cards."
        ));
    }
}
