package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.Set;

@CardRegistration(set = "ICE", collectorNumber = "6")
public class BlackScarab extends Card {

    public BlackScarab() {
        target(TargetFilters.creature())
                // Enchanted creature can't be blocked by black creatures.
                .addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(
                        new PermanentColorInPredicate(Set.of(CardColor.BLACK))))
                // Enchanted creature gets +2/+2 as long as an opponent controls a black permanent.
                .addStaticEffect(new ConditionalEffect(
                        Conditions.anOpponent(new ControlsPermanent(new PermanentColorInPredicate(Set.of(CardColor.BLACK)))),
                        new StaticBoostEffect(2, 2, Subjects.attachedCreature())));
    }
}
