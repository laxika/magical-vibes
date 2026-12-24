package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "GRN", collectorNumber = "140")
public class PauseForReflection extends Card {

    public PauseForReflection() {
        addSpellEffect(PreventDamageEffect.allCombat());
    }
}
