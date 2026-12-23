package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "HBG", collectorNumber = "240")
public class LozhanDragonsLegacy extends Card {

    public LozhanDragonsLegacy() {
        TargetFilter nonCommanderAnyTarget = new AnyTargetPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsPlaneswalkerPredicate(),
                                new PermanentIsBattlePredicate()
                        )),
                        new PermanentNotPredicate(new PermanentIsCommanderPredicate())
                )),
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must not be a commander"
        );
        DealDamageEffect damage = DealDamageEffect.toAnyTarget(new TargetSpellManaValue());

        target(nonCommanderAnyTarget).addTrigger(
                Triggers.youCastSpell().withStackEntryFilter(new StackEntryAnyOfPredicate(List.of(
                        new StackEntryCastWithAdventurePredicate(),
                        new StackEntrySubtypeInPredicate(Set.of(CardSubtype.DRAGON))))),
                damage);
    }
}
