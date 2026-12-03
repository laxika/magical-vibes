package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "124")
public class GiltLeafArchdruid extends Card {

    public GiltLeafArchdruid() {
        // Whenever you cast a Druid spell, you may draw a card.
        addTrigger(Triggers.youCastSpell().withFilter(new CardSubtypePredicate(CardSubtype.DRUID)),
                new MayEffect(new DrawCardEffect(1), "Draw a card?"));

        // Tap seven untapped Druids you control: Gain control of all lands target player controls.
        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(
                        new TapMultiplePermanentsCost(7, new PermanentHasSubtypePredicate(CardSubtype.DRUID)),
                        GainControlOfTargetEffect.of(Subjects.landsTargetPlayerControls(), Duration.PERMANENT)),
                "Tap seven untapped Druids you control: Gain control of all lands target player controls."));
    }
}
