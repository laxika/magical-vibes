package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "198")
public class GideonsMemorial extends Card {

    public GideonsMemorial() {
        // Creature tokens you control get +1/+0 and have vigilance.
        addStaticEffect(new StaticBoostEffect(1, 0, Set.of(Keyword.VIGILANCE),
                Subjects.creaturesYouControl(), new PermanentIsTokenPredicate()));

        // {T}: Add one mana of any color. Spend this mana only to cast a planeswalker spell.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardRestrictedManaOfColorsEffect(
                        ManaColor.COLORS, new ManaRestriction.SubtypeOrPlaneswalkerSpells())),
                "{T}: Add one mana of any color. Spend this mana only to cast a planeswalker spell."
        ));

        // {1}{W}, Discard this card: It deals 4 damage to target attacking or blocking creature.
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{1}{W}",
                List.of(DealDamageEffect.toTargetCreature(4)),
                "{1}{W}, Discard this card: It deals 4 damage to target attacking or blocking creature.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsAttackingPredicate(),
                                        new PermanentIsBlockingPredicate())))),
                        "Target must be an attacking or blocking creature")
        ));
    }
}
