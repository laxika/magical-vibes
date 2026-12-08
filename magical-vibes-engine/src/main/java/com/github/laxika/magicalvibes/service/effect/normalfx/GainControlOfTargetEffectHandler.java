package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link GainControlOfTargetEffect} for every {@code Duration}. Each
 * resolution creates a floating layer-2 control effect per permanent (CR 613.7) whose duration maps via
 * {@code Duration}; expiry and fallback to the next most recent
 * still-active control effect are handled by {@code CreatureControlService}. Control goes to the effect's
 * {@link GainControlOfTargetEffect#gainingPlayer()}, found as it resolves (none: nothing changes), of every permanent
 * the subject names at once ("gain control of all creatures" is one control change), and the step records
 * {@link StepKind#GAIN_CONTROL}: as its amount the permanents whose controller became that player, as its objects every
 * permanent that player now holds under the effect ("untap those creatures", also one they already controlled).
 */
@Component
@RequiredArgsConstructor
public class GainControlOfTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final CreatureControlService creatureControlService;
    private final SubjectResolutionService subjectResolutionService;
    private final DurationClock durationClock;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GainControlOfTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (GainControlOfTargetEffect) effect;
        entry.recordStep(StepKind.GAIN_CONTROL, StepOutcome.NONE);
        List<UUID> gainers = e.gainer() == null ? List.of(entry.getControllerId())
                : subjectResolutionService.players(gameData, entry, e, e.gainer());
        if (gainers.isEmpty()) {
            return;
        }
        Gain gain = new Gain(e.gainer() instanceof PlayerSubject.ItsChooser ? gainers : List.of(gainers.getFirst()));
        Duration duration = e.duration();
        if (duration.anchor() != null) {
            resolveAnchored(gameData, entry, e, gain);
        } else if (Duration.PERMANENT.equals(duration)) {
            resolvePermanent(gameData, entry, e, gain);
        } else if (Duration.UNTIL_END_OF_TURN.equals(duration) || Duration.UNTIL_END_OF_COMBAT.equals(duration)
                || Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(duration)) {
            resolveTemporary(gameData, entry, e, gain);
        } else if (Duration.WHILE_SOURCE_ON_BATTLEFIELD.equals(duration)) {
            resolveWhileSource(gameData, entry, e, gain, true, false);
        } else if (Duration.WHILE_SOURCE_TAPPED.equals(duration)) {
            resolveWhileSource(gameData, entry, e, gain, true, true);
        } else if (Duration.WHILE_SOURCE_REMAINS.equals(duration) || Duration.UNTIL_SOURCE_LEAVES.equals(duration)) {
            resolveWhileSource(gameData, entry, e, gain, false, false);
        } else if (Duration.WHILE_SOURCE_REMAINS_TAPPED.equals(duration)) {
            resolveWhileSource(gameData, entry, e, gain, false, true);
        } else {
            throw new IllegalArgumentException("Unsupported control duration: " + duration);
        }
        entry.recordStep(StepKind.GAIN_CONTROL, new StepOutcome(gain.changed().size(), List.copyOf(gain.held()),
                gain.playerIds()));
    }

    /**
     * Who gains control (each permanent's own chooser for {@code itsChooser()}, else one player), the permanents now
     * held by their gainer under this effect ("untap those creatures", "they gain haste": also one that player already
     * controlled) and, of those, the ones whose controller changed ("for each one they gained control of this way").
     */
    private record Gain(List<UUID> playerIds, List<UUID> held, List<UUID> changed) {

        Gain(List<UUID> playerIds) {
            this(playerIds, new ArrayList<>(), new ArrayList<>());
        }
    }

    /**
     * Gives {@code gain}'s player control of {@code targets} as one simultaneous event ("gain control of all creatures":
     * every control effect begins before any permanent moves), or each target to the player who chose it ("each player
     * gains control of the creature they chose", the same one event), noting each its gainer now holds and each whose
     * controller changed; returns the permanents the control effect was applied to.
     */
    private List<Permanent> apply(GameData gameData, StackEntry entry, GainControlOfTargetEffect e, Gain gain,
                                  List<Permanent> targets, UUID sourcePermanentId) {
        return apply(gameData, entry, e, e.duration(), gain, targets, sourcePermanentId);
    }

    private List<Permanent> apply(GameData gameData, StackEntry entry, GainControlOfTargetEffect e, Duration duration,
                                  Gain gain, List<Permanent> targets, UUID sourcePermanentId) {
        List<Permanent> eligible = new ArrayList<>();
        List<CreatureControlService.ControlGrant> grants = new ArrayList<>();
        Map<UUID, UUID> before = new HashMap<>();
        for (Permanent target : targets) {
            // A "for as long as it [matches]" that no longer holds as the effect begins does nothing (CR 611.2b).
            if (e.maintainTargetPredicate() && !creatureControlService.maintainedPredicateHolds(gameData, e, target,
                    entry.getSourcePermanentId(), entry.getControllerId())) {
                continue;
            }
            if (eligible.stream().anyMatch(p -> p.getId().equals(target.getId()))) {
                continue;
            }
            eligible.add(target);
            before.put(target.getId(), gameQueryService.findPermanentController(gameData, target.getId()));
            List<UUID> gainers = e.gainer() instanceof PlayerSubject.ItsChooser
                    ? subjectResolutionService.playersFor(gameData, entry, e, e.gainer(), target.getId())
                    : gain.playerIds();
            gainers.forEach(gainer -> grants.add(new CreatureControlService.ControlGrant(target, gainer)));
        }
        if (grants.isEmpty()) {
            return List.of();
        }
        String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        List<Permanent> applied = e.gainer() instanceof PlayerSubject.ItsChooser
                ? creatureControlService.applyControlEffects(gameData, grants, e, duration, sourcePermanentId,
                        sourceName)
                : creatureControlService.applyControlEffects(gameData, gain.playerIds().getFirst(), eligible, e,
                        duration, sourcePermanentId, sourceName);
        for (Permanent target : applied) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
            boolean gained = grants.stream().anyMatch(grant -> grant.permanent() == target
                    && grant.newControllerId().equals(controllerId));
            if (!gained) {
                continue;
            }
            gain.held().add(target.getId());
            if (!controllerId.equals(before.get(target.getId()))) {
                gain.changed().add(target.getId());
            }
        }
        return applied;
    }

    private void resolvePermanent(GameData gameData, StackEntry entry, GainControlOfTargetEffect e, Gain gain) {
        // The targets of the effect's own group: another group's permanent target is no target of this effect.
        List<UUID> targetIds = !isTargeted(e) ? named(gameData, entry, e) : entry.targetsForEffect(e);
        if (targetIds.isEmpty() && entry.getTargetIds().isEmpty() && entry.getTargetId() != null && isTargeted(e)) {
            targetIds = List.of(entry.getTargetId());
        }
        // An effect bound to a player group whose permanent target is another group of the same effect
        // ("target opponent gains control of target creature you control") reads every target.
        if (isTargeted(e) && !targetIds.isEmpty() && targetIds.stream().allMatch(gameData.playerIds::contains)) {
            targetIds = entry.getTargetIds().isEmpty() && entry.getTargetId() != null
                    ? List.of(entry.getTargetId()) : entry.getTargetIds();
        }

        for (Permanent target : apply(gameData, entry, e, gain, live(gameData, targetIds), null)) {
            if (e.grantedSubtype() != null) {
                gameData.addFloatingEffect(new FloatingContinuousEffect(
                        UUID.randomUUID(), FaceDownVisibility.ref(gameData, entry).renderPublic(),
                        entry.getSourcePermanentId(),
                        entry.getControllerId(), new GrantSubtypeEffect(e.grantedSubtype(), Subjects.target()),
                        target.getId(), null, null, Duration.PERMANENT, 0));

                gameLogService.append(gameData, GameLog.builder().card(target.getCard()).text(" becomes a " + e.grantedSubtype().getDisplayName() + " in addition to its other types.").build());
            }
        }
    }

    private void resolveTemporary(GameData gameData, StackEntry entry, GainControlOfTargetEffect e, Gain gain) {
        List<UUID> targetIds = !isTargeted(e) ? named(gameData, entry, e) : entry.targetsForEffect(e);
        if (targetIds.isEmpty() && entry.getTargetId() != null && isTargeted(e)) {
            targetIds = List.of(entry.getTargetId());
        }

        for (Permanent target : apply(gameData, entry, e, gain, live(gameData, targetIds), null)) {
            // "When you lose control of the creature, tap it" (Ray of Command, Magus of the Unseen): a delayed
            // triggered ability about the stolen permanent, with no stated duration (CR 603.7b, 603.7c).
            if (e.tapWhenControlLost()) {
                gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.about(
                        entry.getControllerId(), entry.getCard(),
                        new TriggeredAbility(Triggers.youLoseControlOfThis(),
                                new TapPermanentsEffect(Subjects.triggering())),
                        target.getId(), entry.getSourcePermanentId(), false));
            }
        }
    }

    private void resolveWhileSource(GameData gameData, StackEntry entry, GainControlOfTargetEffect e, Gain gain,
                                    boolean requireSourceController, boolean requireSourceTapped) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null) return;

        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    "'s ability has no effect (source left the battlefield)."));
            return;
        }
        Permanent sourceSnapshot = entry.getSourcePermanentSnapshot();
        if (requireSourceController) {
            UUID sourceController = gameQueryService.findPermanentController(gameData, sourcePermanentId);
            if (sourceController == null || !sourceController.equals(entry.getControllerId())
                    || sourceSnapshot != null
                    && source.getControlChangeSequence() != sourceSnapshot.getControlChangeSequence()) {
                gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                        .text("'s ability has no effect (controller no longer controls ")
                        .ref(FaceDownVisibility.ref(gameData, source)).text(").").build());
                return;
            }
        }
        if (requireSourceTapped && (!source.isTapped() || sourceSnapshot != null
                && source.getUntapSequence() != sourceSnapshot.getUntapSequence())) {
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard()).text("'s ability has no effect (")
                    .ref(FaceDownVisibility.ref(gameData, source)).text(" is no longer tapped).").build());
            return;
        }

        List<UUID> targetIds = !isTargeted(e) ? named(gameData, entry, e) : entry.targetsForEffect(e);
        if (targetIds.isEmpty() && entry.getTargetId() != null && isTargeted(e)) {
            targetIds = List.of(entry.getTargetId());
        }
        apply(gameData, entry, e, gain, live(gameData, targetIds), sourcePermanentId);
    }

    /**
     * Control for a duration measured from another permanent or player ("for as long as that Aura is attached to it",
     * Eriette, the Beguiler): the duration locked to what its anchor names now, and control gained only of the
     * permanents it holds for as the effect begins (CR 611.2b: one that already ended does nothing).
     */
    private void resolveAnchored(GameData gameData, StackEntry entry, GainControlOfTargetEffect e, Gain gain) {
        Duration duration = subjectResolutionService.lockDuration(gameData, entry, e, e.duration());
        if (duration == null) {
            return;
        }
        List<UUID> targetIds = !isTargeted(e) ? named(gameData, entry, e) : entry.targetsForEffect(e);
        if (targetIds.isEmpty() && entry.getTargetId() != null && isTargeted(e)) {
            targetIds = List.of(entry.getTargetId());
        }
        List<Permanent> beginning = live(gameData, targetIds).stream()
                .filter(target -> durationClock.beginsAnchored(gameData, entry, e, duration, target.getId()))
                .toList();
        apply(gameData, entry, e, duration, gain, beginning, entry.getSourcePermanentId());
    }

    /** The permanents of {@code ids} still on the battlefield. */
    private List<Permanent> live(GameData gameData, List<UUID> ids) {
        List<Permanent> permanents = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                permanents.add(permanent);
            }
        }
        return permanents;
    }

    private static boolean isTargeted(GainControlOfTargetEffect e) {
        return e.subject() instanceof PermanentSubject.Target;
    }

    /** "That permanent", "that creature": the permanents the effect's subject names, none of them targeted. */
    private List<UUID> named(GameData gameData, StackEntry entry, GainControlOfTargetEffect e) {
        return subjectResolutionService.permanents(gameData, entry, e, e.subject()).stream()
                .map(Permanent::getId)
                .toList();
    }
}
