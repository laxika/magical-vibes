package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "4ED", collectorNumber = "131")
@CardRegistration(set = "SUM", collectorNumber = "102")
@CardRegistration(set = "LEB", collectorNumber = "102")
@CardRegistration(set = "3ED", collectorNumber = "102")
@CardRegistration(set = "2ED", collectorNumber = "102")
@CardRegistration(set = "LEA", collectorNumber = "101")
public class Deathlace extends Card {

    public Deathlace() {
        // Target spell or permanent becomes black (replaces its colors, indefinitely). Spell-or-permanent
        // targeting is inferred from the effect's PERMANENT spec + spell capability, like Purelace.
        addSpellEffect(BecomeColorsEffect.of(CardColor.BLACK, Subjects.target(), Duration.PERMANENT).orTargetSpell());
    }
}
