package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardTypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntrySupertypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "30")
public class IcyReception extends Card {

    public IcyReception() {
        StackEntryAllOfPredicate creatureOrLegendarySpell = new StackEntryAllOfPredicate(List.of(
                new StackEntryNotPredicate(new StackEntryTypeInPredicate(StackEntryType.ABILITIES)),
                new StackEntryAnyOfPredicate(List.of(
                        new StackEntryCardTypeInPredicate(Set.of(CardType.CREATURE)),
                        new StackEntrySupertypeInPredicate(Set.of(CardSupertype.LEGENDARY))))));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Counter target creature or legendary spell unless its controller pays {3}",
                        UnlessPaysEffect.counterUnlessPays(3),
                        new StackEntryPredicateTargetFilter(creatureOrLegendarySpell,
                                "Target must be a creature or legendary spell.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature gets -5/-0 until end of turn",
                        BoostEffect.target(-5, 0),
                        new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(),
                                "Target must be a creature."))
        )));
    }
}
