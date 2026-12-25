package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellWithSingleTargetEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsSingleTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "87")
public class RicochetTrap extends Card {

    public RicochetTrap() {
        addCastingOption(new AlternateHandCast(
                List.of(new ManaCastingCost("{R}")),
                Conditions.anOpponent(Conditions.castSpellThisTurn(new CardColorPredicate(CardColor.BLUE))),
                false));
        target(new StackEntryPredicateTargetFilter(
                new StackEntryIsSingleTargetPredicate(),
                "Target spell must have a single target."
        )).addSpellEffect(new ChangeTargetOfTargetSpellWithSingleTargetEffect());
    }
}
