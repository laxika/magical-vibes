package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "77")
@CardRegistration(set = "HOP", collectorNumber = "16")
@CardRegistration(set = "DDN", collectorNumber = "70")
@CardRegistration(set = "C20", collectorNumber = "127")
public class WhiplashTrap extends Card {

    public WhiplashTrap() {
        addCastingOption(new AlternateHandCast(
                List.of(new ManaCastingCost("{U}")),
                Conditions.anOpponent(
                        Conditions.permanentsEnteredThisTurnAtLeast(2, new CardTypePredicate(CardType.CREATURE))),
                false));

        target(TargetFilters.creature(), 2, 2)
                .addSpellEffect(ReturnToHandEffect.target());
    }
}
