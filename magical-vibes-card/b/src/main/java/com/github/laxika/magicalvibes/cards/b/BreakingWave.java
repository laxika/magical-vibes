package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SimultaneouslyFlipAllPermanentsTapStatesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "INV", collectorNumber = "48")
public class BreakingWave extends Card {

    public BreakingWave() {
        addCastingOption(new FlashSurchargeCast(2));
        addSpellEffect(new SimultaneouslyFlipAllPermanentsTapStatesEffect(Subjects.allCreatures()));
    }
}
