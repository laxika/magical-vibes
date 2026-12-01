package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ONS", collectorNumber = "211")
public class GrandMelee extends Card {

    public GrandMelee() {
        addStaticEffect(new MustAttackEffect(Subjects.allCreatures()));
        addStaticEffect(new MustBlockEachCombatEffect(Subjects.allCreatures()));
    }
}
