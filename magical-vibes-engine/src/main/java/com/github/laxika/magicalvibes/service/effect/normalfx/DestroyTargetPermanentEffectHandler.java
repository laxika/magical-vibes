package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link DestroyTargetPermanentEffect}. A {@code target()} subject destroys the effect's target (every bound
 * target group at once when the effect is bound to several) and may create a token for its controller; any other
 * subject is found by {@link SubjectResolutionService} and its permanents are destroyed as one batch through
 * {@link DestructionSupport#destroyBatch}, which owns indestructible, regeneration and the death replacements. A
 * permanent a non-target subject names that is gone at resolution is simply not destroyed.
 *
 * <p>A batch is a destroy step that records the departure of every permanent it was told to destroy, those that stayed
 * included, so {@code StepKind.DESTROY}'s outcome is what was destroyed (wherever a replacement put it) with the
 * controllers as they were destroyed (CR 608.2h), and a later step counts those that died, or some of them, from the
 * departures; it records even when nothing was destroyed. A set's filter is bound as the effect applies (CR 608.2h):
 * its amounts ("power greater than target creature's power"), the triggering spell's mana value and "shares a creature
 * type with" the named permanents. A set's dead cards are the entry's event cards ("a creature card put into a graveyard
 * this way", Necromantic Selection).
 */
@Component
@RequiredArgsConstructor
public class DestroyTargetPermanentEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DestroyTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var destroy = (DestroyTargetPermanentEffect) effect;
        entry.recordStep(StepKind.DESTROY, StepOutcome.NONE);
        if (!(destroy.subject() instanceof PermanentSubject.Target)) {
            destroyNamedPermanents(gameData, entry, destroy);
            return;
        }
        if (destroy.tokenForController() == null && destroyEveryBoundGroupSimultaneously(gameData, entry, destroy)) {
            return;
        }
        List<UUID> effectTargets = entry.targetsForEffect(effect);
        UUID targetId = destroy.targetGroup() >= 0
                ? entry.targetsForGroup(destroy.targetGroup()).stream().findFirst().orElse(null)
                : effectTargets.isEmpty() ? entry.getTargetId() : effectTargets.getFirst();
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return;
        }

        // Capture the controller before destruction (needed for token creation)
        UUID controllerId = rememberTarget(gameData, entry, target);
        Card card = target.getOriginalCard();
        // Its departure too, so "if that creature dies this way" and "that creature's power" read it (CR 700.4, 608.2h).
        DepartureResult departure = destructionSupport.destroyAndLogDeparture(gameData, target,
                FaceDownVisibility.ref(gameData, entry).renderPublic(), destroy.cannotBeRegenerated());
        entry.recordDestroyDepartures(List.of(departure));
        entry.recordStep(StepKind.DESTROY, departure.destroyed()
                ? StepOutcome.ofObjects(List.of(target.getId()),
                        controllerId == null ? List.of() : List.of(controllerId), movedCard(gameData, target, card))
                : StepOutcome.NONE);

        // Create token for the target's controller if specified
        if (destroy.tokenForController() != null && controllerId != null
                && (!destroy.tokenOnlyForSourceController()
                || controllerId.equals(entry.getControllerId()))) {
            destructionSupport.createTokenForPlayer(gameData, controllerId, destroy.tokenForController(),
                    destroy.tokenCount(), FaceDownVisibility.ref(gameData, entry).renderPublic(),
                    entry.getCard().getSetCode());
        }
    }

    /**
     * Destroys every permanent a subject other than a plain target names, as one event. The targeted part of an
     * {@code allOf} subject keeps the target's last-known controller and power for later instructions; for a
     * triggering subject, "that permanent's controller" later reads the controller it had as it was destroyed.
     */
    private void destroyNamedPermanents(GameData gameData, StackEntry entry, DestroyTargetPermanentEffect destroy) {
        boolean set = destroy.subject().isSet();
        entry.recordDestroyDepartures(List.of());
        List<Permanent> named = subjectResolutionService.permanents(gameData, entry, destroy,
                boundSet(gameData, entry, destroy, destroy.subject()));
        if (named.isEmpty()) {
            if (set) {
                entry.setEventCardIds(List.of());
            }
            return;
        }
        Set<UUID> targeted = new HashSet<>();
        if (destroy.subject() instanceof PermanentSubject.AllOf allOf) {
            for (PermanentSubject part : allOf.subjects()) {
                if (part.declaresTarget()) {
                    targeted.addAll(subjectResolutionService.permanentIds(gameData, entry, destroy, part));
                }
            }
        }
        for (Permanent permanent : named) {
            if (targeted.contains(permanent.getId())) {
                rememberTarget(gameData, entry, permanent);
            }
        }
        if (destroy.subject() instanceof PermanentSubject.Triggering) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, named.getFirst().getId());
            if (controllerId != null) {
                entry.setTriggeringPermanentControllerId(controllerId);
            }
        }
        DestructionSupport.BatchOutcome outcome = destroyAndRecord(gameData, entry, named,
                destroy.cannotBeRegenerated());
        if (set) {
            entry.setEventCardIds(outcome.died().stream().map(permanent -> permanent.getCard().getId()).toList());
        }
    }

    /**
     * {@code subject} with a set's filter bound as the effect applies (CR 608.2h): "with that spell's mana value"
     * (Celestial Kirin) reads the triggering spell, "power greater than target creature's power" and "power at least the
     * chosen number" their amounts, "that share a creature type with the sacrificed creature" the named permanents'
     * creature types. Any other subject is returned as it is.
     */
    private PermanentSubject boundSet(GameData gameData, StackEntry entry, DestroyTargetPermanentEffect destroy,
                                      PermanentSubject subject) {
        return switch (subject) {
            case PermanentSubject.ControlledBy controlledBy -> Subjects.controlledBy(controlledBy.players(),
                    subjectResolutionService.bindPermanentSubjects(gameData, entry, destroy,
                            amountEvaluationService.bindAmounts(gameData,
                                    AmountEvaluationService.bindTriggeringSpellManaValue(gameData,
                                            controlledBy.filter(), entry),
                                    AmountContext.forStackEntry(entry, null))));
            case PermanentSubject.Except except when except.permanents() instanceof PermanentSubject.ControlledBy ->
                    Subjects.except(boundSet(gameData, entry, destroy, except.permanents()), except.excluded());
            default -> subject;
        };
    }

    /**
     * Destroys {@code permanents} as one batch and records the step: the departure of each (CR 608.2h), so its outcome
     * is those actually destroyed (wherever they went; indestructible and regenerated ones were not) with their
     * controllers as they were destroyed.
     */
    private DestructionSupport.BatchOutcome destroyAndRecord(GameData gameData, StackEntry entry,
                                                             List<Permanent> permanents, boolean cannotBeRegenerated) {
        DestructionSupport.BatchOutcome outcome = destructionSupport.destroyBatchWithOutcome(gameData, permanents,
                FaceDownVisibility.ref(gameData, entry).renderPublic(), cannotBeRegenerated);
        entry.recordDestroyDepartures(outcome.results());
        return outcome;
    }

    /**
     * The card a destroyed permanent became in the public zone it went to (its graveyard, or exile under a
     * replacement), for "each card put into a graveyard this way" (CR 400.7j); none for a token or a card that went to
     * a hidden zone.
     */
    private List<MovedCard> movedCard(GameData gameData, Permanent destroyed, Card card) {
        if (card == null || card.isToken()) {
            return List.of();
        }
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (graveyardOwnerId != null) {
            return List.of(new MovedCard(destroyed.getId(), card.getId(), Zone.GRAVEYARD, graveyardOwnerId));
        }
        ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
        if (exiled != null) {
            return List.of(new MovedCard(destroyed.getId(), card.getId(), Zone.EXILE, exiled.ownerId()));
        }
        return List.of();
    }

    /** Records {@code target}'s controller, card, power and toughness as it is destroyed; returns that controller. */
    private UUID rememberTarget(GameData gameData, StackEntry entry, Permanent target) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        if (controllerId != null) {
            entry.getRemovedPermanentControllers().put(target.getId(), controllerId);
        }
        entry.rememberLastKnownPermanentCard(target.getId(), target.getCard());
        entry.getLastKnownPermanentPowers().put(target.getId(),
                gameQueryService.getEffectivePower(gameData, target));
        entry.getLastKnownPermanentToughnesses().put(target.getId(),
                gameQueryService.getEffectiveToughness(gameData, target));
        return controllerId;
    }

    /**
     * One destroy effect bound to several target groups ("destroy target artifact and target
     * enchantment") destroys all of its targets at the same time, so each dying permanent's leaves-
     * the-battlefield abilities see the others die with it. Returns {@code false} when the effect is
     * bound to at most one group.
     */
    private boolean destroyEveryBoundGroupSimultaneously(GameData gameData, StackEntry entry,
                                                          DestroyTargetPermanentEffect destroy) {
        Card targeting = entry.getTargetingCard();
        if (targeting == null) {
            return false;
        }
        Set<Integer> groups = new LinkedHashSet<>();
        for (int occurrence = 0; targeting.getEffectTargetIndex(destroy, occurrence) >= 0; occurrence++) {
            groups.add(targeting.getEffectTargetIndex(destroy, occurrence));
        }
        if (groups.size() < 2) {
            return false;
        }
        Set<UUID> targetIds = new LinkedHashSet<>();
        for (int group : groups) {
            targetIds.addAll(entry.targetsForGroup(group));
        }
        List<Permanent> toDestroy = new ArrayList<>();
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                continue;
            }
            rememberTarget(gameData, entry, target);
            toDestroy.add(target);
        }
        destroyAndRecord(gameData, entry, toDestroy, destroy.cannotBeRegenerated());
        return true;
    }
}
