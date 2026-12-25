package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

/**
 * Turn // Burn — a split card with fuse.
 * <p>
 * Turn {2}{U}: Until end of turn, target creature loses all abilities and becomes a red Weird with
 * base power and toughness 0/1.
 * Burn {1}{R}: Burn deals 2 damage to any target.
 * Fuse {3}{U}{R}: cast both halves as one spell, resolving Turn and then Burn (CR 702.102d).
 * <p>
 * The caster chooses which half (or both) before the spell goes on the stack (CR 709.3), so the
 * three choices are modelled as the modes of one {@link ChooseOneEffect}, each carrying its own
 * total mana cost — the fuse mode's is the two halves combined (CR 702.102c). Turn's transformation
 * is one {@link SequenceEffect} so the fuse mode can declare one target filter per half; shared
 * targets are allowed because fusing both halves onto one creature is legal.
 */
@CardRegistration(set = "DGM", collectorNumber = "134")
@CardRegistration(set = "GK1", collectorNumber = "45")
@CardRegistration(set = "PIO", collectorNumber = "396")
public class TurnBurn extends Card {

    public TurnBurn() {
        setAllowSharedTargets(true);

        TargetFilter creature = TargetFilters.creature();
        TargetFilter anyTarget = new AnyTargetPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate(),
                        new PermanentIsBattlePredicate()
                )),
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be any target");

        CardEffect turn = SequenceEffect.of(
                new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN),
                BecomeColorsEffect.of(CardColor.RED, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.becomes(CardSubtype.WEIRD),
                        Subjects.target()),
                new SetBasePowerToughnessEffect(0, 1));
        CardEffect burn = DealDamageEffect.toAnyTarget(2);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Turn — Until end of turn, target creature loses all abilities and becomes a red Weird with base power and toughness 0/1",
                        turn,
                        creature
                ).withManaCost("{2}{U}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Burn — Deals 2 damage to any target",
                        burn,
                        anyTarget
                ).withManaCost("{1}{R}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Fuse — Turn and then Burn",
                        List.of(turn, burn),
                        List.of(creature, anyTarget)
                ).withManaCost("{3}{U}{R}")
        )));
    }
}
