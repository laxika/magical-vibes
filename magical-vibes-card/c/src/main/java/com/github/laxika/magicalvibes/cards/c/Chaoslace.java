package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "4ED", collectorNumber = "182")
@CardRegistration(set = "SUM", collectorNumber = "141")
@CardRegistration(set = "3ED", collectorNumber = "141")
@CardRegistration(set = "2ED", collectorNumber = "140")
@CardRegistration(set = "LEA", collectorNumber = "139")
@CardRegistration(set = "LEB", collectorNumber = "140")
public class Chaoslace extends Card {

    public Chaoslace() {
        // Target spell or permanent becomes red (replaces its colors, indefinitely). Spell-or-permanent
        // targeting is inferred from the effect's PERMANENT spec + spell capability, like Deathlace.
        addSpellEffect(BecomeColorsEffect.of(CardColor.RED, Subjects.target(), Duration.PERMANENT).orTargetSpell());
    }
}
