package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.GraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The cards in graveyards an instruction of a triggered ability targets, and nothing else ("up to two target creature
 * cards from your graveyard"), as its target group or its effects say.
 *
 * @param predicates        what each card must be
 * @param scope             whose graveyards they are in, unless the event names the graveyard
 * @param minTargets        how many must be chosen, when no target group says so
 * @param maxTargets        how many can be chosen, when no target group says so
 * @param dynamicMaxTargets how many can be chosen when that is counted as the ability goes on the stack, or {@code null}
 * @param maxTotalManaValue the most mana value they may have together, or {@code null}
 * @param maxTotalPower     the most power they may have together, or {@code null}
 * @param singleGraveyard   whether all of them come from one graveyard
 * @param ofTargetPlayer    whether they are in the graveyard of the player the instruction before targets
 */
public record TriggerGraveyardTargets(List<CardPredicate> predicates, GraveyardSearchScope scope, int minTargets,
                                      int maxTargets, DynamicAmount dynamicMaxTargets, DynamicAmount maxTotalManaValue,
                                      Integer maxTotalPower, boolean singleGraveyard, boolean ofTargetPlayer) {

    /**
     * The graveyard cards {@code effects} restricted by {@code targetFilter} target, or {@code null} when a permanent or
     * player could be the target too, or no graveyard card.
     *
     * @param declared whether {@code targetFilter} is the instruction's own, not one the card has for some target
     */
    static TriggerGraveyardTargets of(List<CardEffect> effects, TargetFilter targetFilter, boolean declared) {
        GraveyardCardPredicateTargetFilter filter = targetFilter instanceof GraveyardCardPredicateTargetFilter graveyard
                ? graveyard : null;
        if (filter == null && effects.stream().anyMatch(TriggerGraveyardTargets::choosesPermanentOrPlayer)) {
            return null;
        }
        GraveyardTargetingSupport.Target described = GraveyardTargetingSupport.findTarget(effects);
        if (filter == null && described == null) {
            return null;
        }
        if (described != null && !declared && described.filter() != null
                && !(described.filter() instanceof CardTruePredicate)) {
            filter = null;
        }
        List<CardPredicate> predicates = new ArrayList<>();
        predicates.add(filter == null ? null : filter.predicate());
        predicates.add(described == null ? null : described.filter());
        predicates.removeIf(Objects::isNull);
        CardSubject.TargetGraveyardCards named = EffectResolution.targetGraveyardCards(effects);
        Integer maxTotalPower = named == null ? null : named.maxTotalPower();
        GraveyardSearchScope scope = filter != null ? filter.scope() : described.scope();
        return described == null
                ? new TriggerGraveyardTargets(predicates, scope, 1, 1, null, null, maxTotalPower, false, false)
                : new TriggerGraveyardTargets(predicates, scope, described.minTargets(), described.maxTargets(),
                described.dynamicMaxTargets(), described.maximumManaValue(), maxTotalPower,
                described.singleGraveyard(), false);
    }

    /** The cards {@code effect} targets in the graveyard of the player it targets, or {@code null}. */
    static TriggerGraveyardTargets ofTargetPlayer(CardEffect effect) {
        GraveyardCardChoosingEffect choice = effect.graveyardCardChoice();
        if (choice == null || !effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                || effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                || effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)) {
            return null;
        }
        return new TriggerGraveyardTargets(
                choice.graveyardChoiceFilter() == null ? List.of() : List.of(choice.graveyardChoiceFilter()),
                GraveyardSearchScope.ALL_GRAVEYARDS, choice.graveyardChoiceMinTargets(),
                choice.graveyardChoiceMaxTargets(), null, null, null, true, true);
    }

    /** Whether {@code effect} may target a permanent or a player. */
    static boolean choosesPermanentOrPlayer(CardEffect effect) {
        return effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                || effect.targetSpec().admits(TargetPredicate.Kind.PLAYER);
    }
}
