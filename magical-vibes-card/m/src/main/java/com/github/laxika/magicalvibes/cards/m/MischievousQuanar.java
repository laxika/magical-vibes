package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceDownEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SCG", collectorNumber = "42")
public class MischievousQuanar extends Card {

    public MischievousQuanar() {
        addMorph("{1}{U}{U}");
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{U}{U}",
                List.of(TurnFaceDownEffect.self()),
                "{3}{U}{U}: Turn this creature face down."
        ));
        target(new StackEntryPredicateTargetFilter(
                new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                "Target must be an instant or sorcery spell."
        )).addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS), CopySpellOrAbilityEffect.target());
    }
}
