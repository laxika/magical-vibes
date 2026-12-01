package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "4ED", collectorNumber = "258")
@CardRegistration(set = "SUM", collectorNumber = "208")
@CardRegistration(set = "3ED", collectorNumber = "208")
@CardRegistration(set = "2ED", collectorNumber = "208")
@CardRegistration(set = "LEA", collectorNumber = "207")
@CardRegistration(set = "LEB", collectorNumber = "208")
public class Lifelace extends Card {

    public Lifelace() {
        // Target spell or permanent becomes green (replaces its colors, indefinitely). Spell-or-permanent
        // targeting is inferred from the effect's PERMANENT spec + spell capability, like Glamerdye.
        addSpellEffect(BecomeColorsEffect.of(CardColor.GREEN, Subjects.target(), Duration.PERMANENT).orTargetSpell());
    }
}
