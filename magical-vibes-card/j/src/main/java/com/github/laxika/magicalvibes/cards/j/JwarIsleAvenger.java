package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;

@CardRegistration(set = "OGW", collectorNumber = "58")
public class JwarIsleAvenger extends Card {

    public JwarIsleAvenger() {
        addCastingOption(new AlternateHandCast(
                "{2}{U}",
                Conditions.castAnotherSpellThisTurn(), false));
    }
}
