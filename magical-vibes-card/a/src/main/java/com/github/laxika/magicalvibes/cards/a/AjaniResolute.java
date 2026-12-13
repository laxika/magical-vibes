package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "195")
public class AjaniResolute extends Card {

    private static final String EMBLEM_TEXT = "Creatures you control get +2/+2.";

    public AjaniResolute() {
        // Whenever you gain life, put a loyalty counter on Ajani.
        addTrigger(Triggers.youGainLife(), PutCountersEffect.onSelf(CounterType.LOYALTY, 1));

        // 0: You gain 1 life.
        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(new GainLifeEffect(1)),
                "0: You gain 1 life."
        ));

        // −4: Create Ajani's Pridemate.
        addActivatedAbility(new ActivatedAbility(
                -4,
                List.of(new CreateTokenEffect(
                        1, "Ajani's Pridemate", 2, 2, CardColor.WHITE,
                        List.of(CardSubtype.CAT, CardSubtype.SOLDIER), Set.of(), Set.of(),
                        List.of(new TriggeredAbility(Triggers.youGainLife(),
                                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE))))),
                "−4: Create a 2/2 white Cat Soldier creature token named Ajani's Pridemate with \"Whenever you gain life, put a +1/+1 counter on this token.\""
        ));

        // −10: Emblem with "Creatures you control get +2/+2."
        addActivatedAbility(new ActivatedAbility(
                -10,
                List.of(new CreateEmblemEffect(
                        List.of(new StaticBoostEffect(2, 2, Subjects.otherCreaturesYouControl())),
                        EMBLEM_TEXT)),
                "−10: You get an emblem with \"" + EMBLEM_TEXT + "\""
        ));
    }
}
