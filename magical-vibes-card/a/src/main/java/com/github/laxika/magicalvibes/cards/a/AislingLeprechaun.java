package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LEG", collectorNumber = "173")
public class AislingLeprechaun extends Card {

    public AislingLeprechaun() {
        addTrigger(Triggers.blocks(), BecomeColorsEffect.of(CardColor.GREEN, Subjects.target(), Duration.PERMANENT));
        addTrigger(Triggers.becomesBlocked(), TriggerOptions.EACH_BLOCKER, BecomeColorsEffect.of(CardColor.GREEN, Subjects.target(), Duration.PERMANENT));
    }
}
