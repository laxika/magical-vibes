package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardWithConditionalBonusEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantUnearthToTargetCreatureCardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTargetGraveyardCardCastEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;

/** What the effects of an ability say about the graveyard cards it targets. */
public final class GraveyardTargetingSupport {

    private GraveyardTargetingSupport() {
    }

    /** The graveyard cards the first of {@code effects} that targets any describes, or {@code null}. */
    public static Target findTarget(List<CardEffect> effects) {
        for (CardEffect effect : effects) {
            CardEffect targetEffect = unwrapTargetingWrappers(effect);
            // A "you may [exile this, then return target cards]" bundle keeps its steps in a
            // SequenceEffect, so the targeting step lives one level deeper (Iname, Life Aspect).
            if (targetEffect instanceof SequenceEffect sequence) {
                Target nested = findTarget(sequence.steps());
                if (nested != null) {
                    return nested;
                }
                continue;
            }
            if (targetEffect instanceof RollD20Effect rollD20) {
                Target nested = findTarget(java.util.stream.Stream.of(
                                rollD20.zeroOrLess(), rollD20.oneToNine(), rollD20.tenToNineteen(), rollD20.twenty())
                        .filter(java.util.Objects::nonNull)
                        .toList());
                if (nested != null) {
                    return nested;
                }
                continue;
            }
            Target target = targetOf(targetEffect);
            if (target != null) {
                return target;
            }
        }
        return null;
    }

    private static CardEffect unwrapTargetingWrappers(CardEffect effect) {
        CardEffect unwrapped = effect;
        while (true) {
            if (unwrapped instanceof MayEffect may) {
                unwrapped = may.wrapped();
            } else if (unwrapped instanceof ConditionalEffect conditional) {
                unwrapped = conditional.wrapped();
            } else if (unwrapped instanceof UnlessPaysEffect unless && unless.ifPaid() != null) {
                unwrapped = unless.ifPaid();
            } else {
                return unwrapped;
            }
        }
    }

    private static Target targetOf(CardEffect effect) {
        if (!effect.graveyardTargets().isEmpty()) {
            CardSubject.TargetGraveyardCards group = effect.graveyardTargets().getFirst();
            return group.ofTargetPlayer() ? null : new Target(group.filter(), group.scope(), group.minTargets(),
                    group.maxTargets(), group.max() instanceof Fixed ? null : group.max(),
                    group.together() instanceof Together.TotalManaValueAtMost(DynamicAmount most) ? most : null,
                    group.maxTotalPower(), group.singleGraveyard());
        }
        if (effect instanceof ExileGraveyardCardWithConditionalBonusEffect exile) {
            return new Target(exile.filter(), exile.graveyardScope(), 1, 1, null);
        }
        if (effect instanceof ExileCardsEffect exile) {
            GraveyardSearchScope scope = effect.targetSpec().graveyardScope().orElse(null);
            if (scope != null) {
                int minTargets = exile.allowZeroTargets() ? 0
                        : exile.exactTargetCount() ? exile.count() : Math.min(1, exile.count());
                return new Target(exile.filter(), scope, minTargets, exile.count(), null);
            }
        }
        if (effect instanceof CastCardEffect cast
                && cast.cards() instanceof CardSubject.TargetCard castTarget
                && castTarget.declaresTarget()) {
            return new Target(castTarget.filter(), castTarget.scope(), 1, 1, null);
        }
        if (effect instanceof GrantTargetGraveyardCardCastEffect grantCast) {
            return new Target(grantCast.filter(), grantCast.scope(), 1, 1, null);
        }
        if (effect instanceof GrantAbilityToGraveyardCardsEffect grant
                && grant.cards() instanceof CardSubject.TargetCard grantTarget
                && grantTarget.declaresTarget()) {
            return new Target(grantTarget.filter(), grantTarget.scope(), 1, 1, null);
        }
        if (effect instanceof PerpetuallyGrantUnearthToTargetCreatureCardEffect) {
            return new Target(PerpetuallyGrantUnearthToTargetCreatureCardEffect.targetFilter(),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1, 1, null);
        }
        if (effect instanceof ReturnCardFromGraveyardEffect returnEffect && returnEffect.targetGraveyard()) {
            return new Target(returnEffect.filter(), returnEffect.source(), returnEffect.upTo() ? 0 : 1, 1,
                    returnEffect.dynamicMaxManaValue());
        }
        GraveyardSearchScope declaredScope = effect.targetSpec().graveyardScope().orElse(null);
        if (declaredScope != null) {
            return new Target(effect.targetSpec().graveyardCardPredicate().orElse(null), declaredScope,
                    effect.hasOptionalTarget() ? 0 : 1, 1, null);
        }
        return null;
    }

    /**
     * The target cards in graveyards found on a trigger's effects.
     *
     * @param minTargets        how many it requires
     * @param maxTargets        how many it may target
     * @param dynamicMaxTargets how many it may target when that is counted as the ability goes on the stack, or
     *                          {@code null}
     * @param maximumManaValue  the most mana value the one target, or several together, may have; {@code null} for no limit
     * @param maximumPower      the most power they may have together; {@code null} for no limit
     * @param singleGraveyard   whether all of them come from one graveyard
     */
    public record Target(CardPredicate filter, GraveyardSearchScope scope, int minTargets, int maxTargets,
                         DynamicAmount dynamicMaxTargets, DynamicAmount maximumManaValue, Integer maximumPower,
                         boolean singleGraveyard) {

        private Target(CardPredicate filter, GraveyardSearchScope scope, int minTargets, int maxTargets,
                       DynamicAmount maximumManaValue) {
            this(filter, scope, minTargets, maxTargets, null, maximumManaValue, null, false);
        }
    }
}
