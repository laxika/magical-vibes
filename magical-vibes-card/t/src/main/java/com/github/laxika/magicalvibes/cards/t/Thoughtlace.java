package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "4ED", collectorNumber = "107")
@CardRegistration(set = "SUM", collectorNumber = "85")
@CardRegistration(set = "3ED", collectorNumber = "85")
@CardRegistration(set = "2ED", collectorNumber = "83")
@CardRegistration(set = "LEA", collectorNumber = "82")
@CardRegistration(set = "LEB", collectorNumber = "83")
public class Thoughtlace extends Card {

    public Thoughtlace() {
        // Target spell or permanent becomes blue (replaces its colors, indefinitely). Spell-or-permanent
        // targeting is inferred from the effect's PERMANENT spec + spell capability, like Glamerdye.
        addSpellEffect(BecomeColorsEffect.of(CardColor.BLUE, Subjects.target(), Duration.PERMANENT).orTargetSpell());
    }
}
