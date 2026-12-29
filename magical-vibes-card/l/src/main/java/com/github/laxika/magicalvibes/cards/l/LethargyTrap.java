package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;

@CardRegistration(set = "ZEN", collectorNumber = "51")
public class LethargyTrap extends Card {

    public LethargyTrap() {
        addCastingOption(new AlternateHandCast(
                "{U}",
                Conditions.permanentsOnBattlefieldAtLeast(3, new PermanentIsAttackingPredicate()),
                false));
        addSpellEffect(BoostEffect.allCreatures(-3, 0, new PermanentIsAttackingPredicate()));
    }
}
