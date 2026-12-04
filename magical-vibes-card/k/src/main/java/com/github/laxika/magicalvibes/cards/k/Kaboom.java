package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.RevealUntilNonlandBottomThenDealManaValueDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;

@CardRegistration(set = "ONS", collectorNumber = "214")
public class Kaboom extends Card {

    public Kaboom() {
        // "For each of them": the whole process for one target after another, in turn order (2022-09-09 ruling).
        target(0, 99).addSpellEffect(RepeatEffect.forEachTarget(
                new RevealUntilNonlandBottomThenDealManaValueDamageEffect(TargetPredicates.playerOrPlaneswalker())));
    }
}
