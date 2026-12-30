package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GoadEquippedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectsToCounterBearersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCantBlockMatchingCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;

/** Installs source-independent continuous effects keyed to a counter on the affected permanent. */
@Component
public class GrantEffectsToCounterBearersEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantEffectsToCounterBearersEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var rule = (GrantEffectsToCounterBearersEffect) effect;
        if (!rule.boundToTargetCard()) {
            PermanentPredicate scope = new PermanentHasCountersPredicate(rule.counterType());
            if (!ruleAlreadyEstablished(gameData, rule, scope, entry.getControllerId())) {
                rule.effects().forEach(granted -> addFloating(gameData, entry, granted, null, scope, false));
            }
            return;
        }
        for (UUID targetId : targetIds(entry, rule)) {
            Permanent bound = findPermanentOfCard(gameData, targetId);
            if (bound == null || bound.getCounterCount(rule.counterType()) <= 0) {
                continue;
            }
            PermanentPredicate boundPredicate = new PermanentIsSpecificPermanentPredicate(bound.getId());
            PermanentPredicate scope = new PermanentAllOfPredicate(List.of(boundPredicate,
                    new PermanentHasCountersPredicate(rule.counterType(),
                            bound.getLastCounterRemovalVersions().getOrDefault(rule.counterType(), 0L))));
            for (CardEffect declared : rule.effects()) {
                CardEffect granted = narrowedToBoundPermanent(declared, boundPredicate);
                // An effect that names the permanent is on it; a rule about creatures is judged by its own predicate.
                addFloating(gameData, entry, granted, namesItsTarget(granted) ? bound.getId() : null, scope, true);
            }
        }
    }

    private static void addFloating(GameData gameData, StackEntry entry, CardEffect effect, UUID affectedPermanentId,
                                    PermanentPredicate scope, boolean expiresWithScope) {
        String sourceName = entry.getCard() != null ? FaceDownVisibility.ref(gameData, entry).renderPublic() : null;
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), sourceName, null,
                entry.getControllerId(), effect, affectedPermanentId, null, scope, Duration.PERMANENT, 0,
                expiresWithScope));
    }

    /** The cards the entry targeted in a zone they left since, else its targets on the battlefield. */
    private static List<UUID> targetIds(StackEntry entry, CardEffect rule) {
        if (entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty()) {
            return List.of(entry.getTargetCardIds().getFirst());
        }
        List<UUID> targets = entry.targetsForEffect(rule);
        if (!targets.isEmpty()) {
            return targets;
        }
        return entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId());
    }

    private static boolean namesItsTarget(CardEffect effect) {
        return effect instanceof GrantCardTypeEffect type && type.subject() instanceof PermanentSubject.Target
                || effect instanceof GrantSubtypeEffect subtype && subtype.subject() instanceof PermanentSubject.Target
                || effect instanceof GrantColorEffect color && color.subject() instanceof PermanentSubject.Target
                || effect instanceof SetBasePowerToughnessEffect base && base.subject() instanceof PermanentSubject.Target;
    }

    /** Restricts the effects that carry their own affected-creature predicate to the bound permanent. */
    private static CardEffect narrowedToBoundPermanent(CardEffect effect, PermanentPredicate bound) {
        if (effect instanceof GoadEquippedCreatureEffect goad) {
            return GoadEquippedCreatureEffect.matching(
                    new PermanentAllOfPredicate(List.of(bound, goad.affectedPredicate())));
        }
        if (effect instanceof MatchingCreaturesCantBlockMatchingCreaturesEffect restriction) {
            return new MatchingCreaturesCantBlockMatchingCreaturesEffect(
                    new PermanentAllOfPredicate(List.of(bound, restriction.blockerPredicate())),
                    restriction.attackerPredicate(), restriction.description());
        }
        return effect;
    }

    private static Permanent findPermanentOfCard(GameData gameData, UUID cardId) {
        List<Permanent> found = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (permanent.getId().equals(cardId) || permanent.getCard().getId().equals(cardId)) {
                found.add(permanent);
            }
        });
        return found.isEmpty() ? null : found.getFirst();
    }

    private boolean ruleAlreadyEstablished(GameData gameData, GrantEffectsToCounterBearersEffect rule,
                                           PermanentPredicate scope, UUID controllerId) {
        synchronized (gameData.floatingEffects) {
            return rule.effects().stream().allMatch(grantedEffect -> gameData.floatingEffects.stream()
                    .anyMatch(floating -> scope.equals(floating.scope())
                            && Objects.equals(controllerId, floating.controllerId())
                            && grantedEffect.equals(floating.effect())));
        }
    }
}
