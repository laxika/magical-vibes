package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "135")
public class LavaballTrap extends Card {

    public LavaballTrap() {
        addCastingOption(new AlternateHandCast(
                List.of(new ManaCastingCost("{3}{R}{R}")),
                Conditions.anOpponent(
                        Conditions.permanentsEnteredThisTurnAtLeast(2, new CardTypePredicate(CardType.LAND))),
                false));

        DestroyTargetPermanentEffect destroy = new DestroyTargetPermanentEffect();
        target(landFilter("First target must be a land"))
                .addSpellEffect(destroy);
        target(landFilter("Second target must be a land"))
                .bindEffect(destroy);
        addSpellEffect(DealDamageEffect.toEachCreature(4));
    }

    private static PermanentPredicateTargetFilter landFilter(String description) {
        return new PermanentPredicateTargetFilter(new PermanentIsLandPredicate(), description);
    }
}
