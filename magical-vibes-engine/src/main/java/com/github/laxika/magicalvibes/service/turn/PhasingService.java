package com.github.laxika.magicalvibes.service.turn;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.PreventPhaseOutEffect;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PhasedOutHeldEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentsCantPhaseInEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.PermanentChange;
import com.github.laxika.magicalvibes.model.rules.PermanentChangeEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatRemoval;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.normalfx.AscendEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PreparedSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phasing (CR 702.26), the first turn-based action of the untap step (CR 502.1): before the active
 * player untaps, every phased-in permanent with phasing that they control phases out, and every
 * phased-out permanent that phased out under their control phases in — simultaneously.
 *
 * <p>A phased-out permanent "is treated as though it does not exist" (CR 702.26b), so instead of
 * flagging it in place this service moves the {@code Permanent} object off its battlefield and into
 * {@link GameData#phasedOutPermanents}. Every battlefield query, continuous effect, state-based
 * action and combat check therefore ignores it for free. Phasing is not a zone change
 * (CR 702.26d): the same object comes back with its counters, damage, attachments and CR 613.7
 * timestamp intact, and no enter/leave-the-battlefield trigger fires either way.
 *
 * <p>Auras and Equipment attached to a permanent that phases out phase out "indirectly" alongside
 * it (CR 702.26g) and never phase in on their own — they come back with their host, even when a
 * different player controls them. That is what {@link Permanent#isPhasedOutIndirectly()} records.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PhasingService {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PreparedSupport preparedSupport;
    private final DurationClock durationClock;
    private final AscendEffectHandler ascendEffectHandler;
    private final org.springframework.beans.factory.ObjectProvider<CreatureControlService> creatureControlServiceProvider;

    /**
     * Runs the untap step's phasing turn-based action for {@code activePlayerId}. Both directions
     * are computed before anything moves, so they happen simultaneously (CR 502.1).
     *
     * @param gameData       the current game state to modify
     * @param activePlayerId the player whose untap step is being processed
     */
    public void applyPhasing(GameData gameData, UUID activePlayerId) {
        Map<Permanent, UUID> phasingIn = permanentsCantPhaseIn(gameData)
                ? Map.of() : collectPhasingIn(gameData, activePlayerId);
        Set<Permanent> phasingOut = collectPhasingOut(gameData, activePlayerId);
        if (phasingIn.isEmpty() && phasingOut.isEmpty()) {
            return;
        }

        phasingIn.forEach((permanent, phasedOutUnder) -> phaseIn(gameData, permanent, phasedOutUnder));

        clearSourceLeavePhaseOuts(gameData, phasingIn.keySet());
        movePhasedOut(gameData, phasingOut);
        checkAscend(gameData, phasingIn);

        logPhasing(gameData, activePlayerId, phasingIn.keySet(), phasingOut);
    }

    /**
     * Time and Tide: simultaneously, all phased-out creatures phase in and all creatures with
     * phasing phase out, regardless of controller. Both halves are collected before anything moves,
     * so a creature that phases in does not also phase out from the same resolution. Attachments
     * follow their hosts (CR 702.26g); phased-out noncreatures and noncreature permanents with
     * phasing are left alone.
     *
     * @param gameData the current game state to modify
     */
    public void applyTimeAndTide(GameData gameData) {
        Map<Permanent, UUID> phasingIn = permanentsCantPhaseIn(gameData)
                ? Map.of() : collectAllPhasedOutCreaturesPhasingIn(gameData);
        Set<Permanent> phasingOut = collectAllCreaturesWithPhasingPhasingOut(gameData);
        if (phasingIn.isEmpty() && phasingOut.isEmpty()) {
            return;
        }

        phasingIn.forEach((permanent, phasedOutUnder) -> phaseIn(gameData, permanent, phasedOutUnder));

        clearSourceLeavePhaseOuts(gameData, phasingIn.keySet());
        movePhasedOut(gameData, phasingOut);
        checkAscend(gameData, phasingIn);

        if (!phasingOut.isEmpty()) {
            GameText names = names(gameData, phasingOut);
            gameLogService.append(gameData, GameLog.builder().text(names).text(" phases out.").build());
            log.info("Game {} - {} phases out (Time and Tide)", gameData.id, names);
        }
        if (!phasingIn.isEmpty()) {
            GameText names = names(gameData, phasingIn.keySet());
            gameLogService.append(gameData, GameLog.builder().text(names).text(" phases in.").build());
            log.info("Game {} - {} phases in (Time and Tide)", gameData.id, names);
        }
    }

    /**
     * Phases out the given permanents right now, outside the untap step's turn-based action — for
     * effects that make something phase out on resolution (e.g. Dream Fighter). Everything attached
     * to them phases out indirectly alongside (CR 702.26g), and each phased-out permanent is removed
     * from combat (CR 506.4). Because they phase out directly, they phase in during their
     * controller's next untap step even without the phasing keyword (CR 702.26a).
     *
     * @param gameData   the current game state to modify
     * @param permanents the permanents to phase out; those no longer on a battlefield are ignored
     */
    public void phaseOut(GameData gameData, Collection<Permanent> permanents) {
        Set<Permanent> phasingOut = new LinkedHashSet<>();
        Deque<Permanent> pending = new ArrayDeque<>();
        permanents.stream()
                .filter(permanent -> controllerOf(gameData, permanent) != null)
                .filter(permanent -> canPhaseOut(gameData, permanent))
                .forEach(permanent -> {
                    permanent.setPhasedOutIndirectly(false);
                    if (phasingOut.add(permanent)) {
                        pending.add(permanent);
                    }
                });
        expandAttachments(gameData, pending, phasingOut);
        if (phasingOut.isEmpty()) {
            return;
        }

        movePhasedOut(gameData, phasingOut);

        GameText names = names(gameData, phasingOut);
        gameLogService.append(gameData, GameLog.builder().text(names).text(" phases out.").build());
        log.info("Game {} - {} phases out", gameData.id, names);
    }

    /** Phases out the given permanents and holds them out until the next planeswalk. */
    public void phaseOutUntilPlaneswalk(GameData gameData, Collection<Permanent> permanents) {
        List<Permanent> directPermanents = permanents.stream()
                .filter(permanent -> controllerOf(gameData, permanent) != null)
                .filter(permanent -> canPhaseOut(gameData, permanent))
                .toList();
        phaseOut(gameData, directPermanents);
        directPermanents.stream()
                .filter(permanent -> findPhasedOutPermanent(gameData, permanent.getId()) != null)
                .forEach(permanent -> hold(gameData, "Planar phasing", null, controllerOf(gameData, permanent),
                        permanent, new PhasedOutHeldEffect(true, false), Duration.UNTIL_PLANESWALK));
    }

    /** Phases in permanents held by a planar effect when any player planeswalks. */
    public void phaseInUntilPlaneswalk(GameData gameData) {
        for (FloatingContinuousEffect held : gameData.floatingEffectsOfTypes(PhasedOutHeldEffect.class)) {
            if (held.duration().end() == Duration.End.PLANESWALK) {
                gameData.endFloatingEffect(held);
                phaseInHeld(gameData, held.affectedPermanentId(), ((PhasedOutHeldEffect) held.effect()).tapsOnPhaseIn());
            }
        }
    }

    /**
     * Keeps {@code permanent}, which phased out directly, from phasing in during its controller's untap step for as
     * long as {@code duration} says. The hold is a floating effect, so the duration clock ends it.
     */
    private void hold(GameData gameData, String sourceName, UUID sourcePermanentId, UUID controllerId,
                      Permanent permanent, PhasedOutHeldEffect held, Duration duration) {
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(sourceName, sourcePermanentId, controllerId,
                held, permanent.getId(), duration));
    }

    /**
     * Phases in {@code permanentId}, a phased-out permanent a hold on it has just let go, with everything attached to it
     * (CR 702.26g), unless another hold still keeps it out or phasing in is prevented; it is tapped as it phases in when
     * {@code tapsOnPhaseIn}.
     */
    public void phaseInHeld(GameData gameData, UUID permanentId, boolean tapsOnPhaseIn) {
        Map<Permanent, UUID> phasingIn = permanentsCantPhaseIn(gameData)
                ? Map.of() : collectSpecificPhasingIn(gameData, Set.of(permanentId));
        phasingIn.forEach((permanent, phasedOutUnder) -> {
            phaseIn(gameData, permanent, phasedOutUnder);
            if (tapsOnPhaseIn && permanent.getId().equals(permanentId)) {
                permanent.tap();
            }
        });
        checkAscend(gameData, phasingIn);
        if (!phasingIn.isEmpty()) {
            GameText names = names(gameData, phasingIn.keySet());
            gameLogService.append(gameData, GameLog.builder().text(names).text(" phases in.").build());
            log.info("Game {} - {} phases in as its hold ends", gameData.id, names);
        }
    }

    /** Phases a creature out and prevents its normal untap-step phase-in until the source leaves. */
    public void phaseOutUntilSourceLeaves(GameData gameData, Permanent source, Permanent target) {
        phaseOutUntilSourceLeaves(gameData, source, target, false);
    }

    /**
     * As {@link #phaseOutUntilSourceLeaves(GameData, Permanent, Permanent)}; when {@code tapsOnPhaseIn}
     * is {@code true} the target is tapped as it phases back in once the source leaves.
     */
    public void phaseOutUntilSourceLeaves(GameData gameData, Permanent source, Permanent target,
                                          boolean tapsOnPhaseIn) {
        if (source == null || target == null || source.getId() == null || target.getId() == null) {
            return;
        }

        phaseOut(gameData, List.of(target));
        if (findPhasedOutPermanent(gameData, target.getId()) != null) {
            hold(gameData, FaceDownVisibility.ref(gameData, source).renderPublic(), source.getId(),
                    gameData.findControllerOf(source), target,
                    new PhasedOutHeldEffect(true, tapsOnPhaseIn), Duration.UNTIL_SOURCE_LEAVES);
        }
    }

    /** Phases out permanents and holds them out through the end of the controller's next turn. */
    public void phaseOutUntilEndOfNextTurn(GameData gameData, Collection<Permanent> permanents,
                                           UUID controllerId) {
        List<Permanent> directPermanents = permanents.stream()
                .filter(permanent -> controllerOf(gameData, permanent) != null)
                .filter(permanent -> canPhaseOut(gameData, permanent))
                .toList();
        phaseOut(gameData, directPermanents);
        directPermanents.stream()
                .filter(permanent -> findPhasedOutPermanent(gameData, permanent.getId()) != null)
                .forEach(permanent -> hold(gameData, "Phasing", null, controllerId, permanent,
                        new PhasedOutHeldEffect(false, false), Duration.UNTIL_END_OF_YOUR_NEXT_TURN));
    }

    /**
     * Phases out a permanent that "can't phase in for as long as you control" {@code source} (The Phasing of Zhalfir):
     * a hold with {@code WHILE_SOURCE_CONTROLLED} keeps it out of its controller's untap-step phase-in. A duration that
     * never starts, because {@code sourceControllerId} no longer controls the source, holds nothing (CR 611.2b).
     */
    public void phaseOutWhileSourceControlled(GameData gameData, Permanent source, Permanent target,
                                              UUID sourceControllerId) {
        if (target == null || target.getId() == null) {
            return;
        }

        phaseOut(gameData, List.of(target));
        if (source == null || source.getId() == null || sourceControllerId == null
                || !sourceControllerId.equals(gameData.findControllerOf(source))
                || findPhasedOutPermanent(gameData, target.getId()) == null) {
            return;
        }
        hold(gameData, FaceDownVisibility.ref(gameData, source).renderPublic(), source.getId(), sourceControllerId,
                target,
                new PhasedOutHeldEffect(false, false), Duration.WHILE_SOURCE_CONTROLLED);
    }

    /**
     * Phases out a permanent that "can't phase in for as long as" {@code source} "remains tapped" (The Pandorica): a
     * hold with {@code WHILE_SOURCE_REMAINS_TAPPED}, which holds nothing when the source isn't tapped (CR 611.2b). The
     * permanent is also recorded as the one the source's "that permanent phases in" ability refers to.
     */
    public void phaseOutWhileSourceTapped(GameData gameData, Permanent source, Permanent target) {
        if (target == null || target.getId() == null) {
            return;
        }

        phaseOut(gameData, List.of(target));
        if (source == null || source.getId() == null
                || findPhasedOutPermanent(gameData, target.getId()) == null) {
            return;
        }

        gameData.permanentsPhasedOutBySource
                .computeIfAbsent(source.getId(), ignored -> ConcurrentHashMap.newKeySet())
                .add(target.getId());
        if (source.isTapped()) {
            hold(gameData, FaceDownVisibility.ref(gameData, source).renderPublic(), source.getId(),
                    gameData.findControllerOf(source), target,
                    new PhasedOutHeldEffect(false, false), Duration.WHILE_SOURCE_REMAINS_TAPPED);
        }
    }

    /** Phases in every permanent linked to a source that became untapped or left the battlefield. */
    public void phaseInLinkedPermanents(GameData gameData, UUID sourcePermanentId) {
        Set<UUID> targetIds = gameData.permanentsPhasedOutBySource.remove(sourcePermanentId);
        if (targetIds == null || targetIds.isEmpty()) {
            return;
        }

        Map<Permanent, UUID> phasingIn = permanentsCantPhaseIn(gameData)
                ? Map.of() : collectSpecificPhasingIn(gameData, targetIds);
        phasingIn.forEach((permanent, phasedOutUnder) -> phaseIn(gameData, permanent, phasedOutUnder));
        clearSourceLeavePhaseOuts(gameData, phasingIn.keySet());
        checkAscend(gameData, phasingIn);

        if (!phasingIn.isEmpty()) {
            GameText names = names(gameData, phasingIn.keySet());
            gameLogService.append(gameData, GameLog.builder().text(names).text(" phases in.").build());
            log.info("Game {} - {} phases in from a linked source", gameData.id, names);
        }
    }

    /**
     * Phases in every creature held by a source-leave phase-out of {@code sourcePermanentId} as that source leaves the
     * battlefield: the duration clock ends the holds and phases them in.
     */
    public void phaseInWhenSourceLeaves(GameData gameData, UUID sourcePermanentId) {
        durationClock.sourceLeft(gameData, sourcePermanentId);
    }

    /**
     * Phases one permanent back in. It leaves the phased-out list of the player it phased out under
     * (CR 702.26a) and returns to the battlefield of whoever controls it now: a control effect that
     * ended or began while it was phased out has already settled who that is (CR 613.1b), so the
     * permanent arrives under that player and counts as a new control change (CR 302.6).
     * Phasing itself never changes control, so without such an effect it returns to the same player.
     */
    private void phaseIn(GameData gameData, Permanent permanent, UUID phasedOutUnder) {
        phasedOutList(gameData, phasedOutUnder).remove(permanent);
        permanent.setPhasedOutIndirectly(false);
        // It is what the effects there now make it, and is recorded anew when it leaves.
        permanent.setLastKnownBonus(null);
        UUID controllerId = phaseInController(gameData, permanent, phasedOutUnder);
        gameData.playerBattlefields
                .computeIfAbsent(controllerId, id -> gameData.newBattlefieldList())
                .add(permanent);
        if (!controllerId.equals(phasedOutUnder)) {
            permanent.recordControlChange();
            permanent.setSummoningSick(true);
            UUID ownerId = permanent.getOriginalCard().getOwnerId();
            if (controllerId.equals(gameData.stolenCreatures.get(permanent.getId()))
                    || controllerId.equals(ownerId)) {
                gameData.stolenCreatures.remove(permanent.getId());
            }
        }
        preparedSupport.recreatePreparedCopyOnPhaseIn(gameData, permanent, controllerId);
        gameData.rulesEvents.emit(new PermanentChangeEvent(PermanentChange.PHASED_IN, new Permanent(permanent),
                controllerId));
    }

    /**
     * Gives the city's blessing to each player whose ascend permanent now sees ten or more permanents (CR 702.131b),
     * once everything that phases in and out at the same time has done so.
     */
    private void checkAscend(GameData gameData, Map<Permanent, UUID> phasedIn) {
        if (!phasedIn.isEmpty()) {
            gameData.orderedPlayerIds.forEach(playerId -> ascendEffectHandler.checkPermanentAscend(gameData, playerId));
        }
    }

    private UUID phaseInController(GameData gameData, Permanent permanent, UUID phasedOutUnder) {
        if (gameData.newestControlEffectFor(permanent.getId()) == null
                && !gameData.stolenCreatures.containsKey(permanent.getId())) {
            return phasedOutUnder;
        }
        UUID derived = gameData.deriveControllerOf(permanent.getId());
        return derived != null && gameData.playerBattlefields.containsKey(derived) ? derived : phasedOutUnder;
    }

    /**
     * Moves each permanent off its controller's battlefield into {@link GameData#phasedOutPermanents},
     * clearing its combat state on the way out (CR 506.4 — a permanent that phases out is removed
     * from combat).
     */
    private void movePhasedOut(GameData gameData, Set<Permanent> phasingOut) {
        // One phasing event (CR 603.2c); its abilities look back to just before it (CR 603.10b).
        gameData.rulesEvents.beginBatch();
        try {
            // Nothing affects a permanent while it is phased out (CR 702.26b): it stays what it was before the event.
            Map<Permanent, Object> bonuses = new LinkedHashMap<>();
            gameQueryService.withQueryScope(gameData, () -> {
                phasingOut.forEach(permanent ->
                        bonuses.put(permanent, gameQueryService.computeStaticBonus(gameData, permanent)));
                return null;
            });
            bonuses.forEach(gameData::recordLastKnownBonus);
            phasingOut.forEach(permanent -> movePhasedOut(gameData, permanent));
            // CR 702.26f: the "for as long as" effects that track a permanent that phased out end, as they can no
            // longer see it; control a stolen permanent was under for as long as one held goes back at once.
            boolean controlEnded = false;
            for (Permanent permanent : phasingOut) {
                controlEnded |= durationClock.trackedPermanentPhasedOut(gameData, permanent.getId()).stream()
                        .anyMatch(FloatingContinuousEffect::isControlEffect);
            }
            if (controlEnded) {
                creatureControlServiceProvider.getObject().reconcileControl(gameData);
            }
        } finally {
            gameData.rulesEvents.endBatch();
        }
    }

    private void movePhasedOut(GameData gameData, Permanent permanent) {
        UUID controllerId = controllerOf(gameData, permanent);
        if (controllerId == null) {
            return;
        }
        gameData.rulesEvents.emit(new PermanentChangeEvent(PermanentChange.PHASED_OUT, new Permanent(permanent),
                controllerId));
        if (gameData.currentStep != null && gameData.currentStep.isCombatPhase()) {
            permanent.rollOverCombatAttackRecord();
        }
        CombatRemoval.removeFromCombat(gameData, permanent);
        preparedSupport.releasePreparedCopyOnPhaseOut(gameData, permanent);
        gameData.playerBattlefields.get(controllerId).remove(permanent);
        phasedOutList(gameData, controllerId).add(permanent);
    }

    /**
     * The permanents that phase in this untap step, mapped to the player who controlled them when
     * they phased out (they return to that player's battlefield — phasing never changes control).
     * Only permanents that phased out <em>directly</em> under the active player's control phase in,
     * dragging everything attached to them along (CR 702.26g).
     */
    private Map<Permanent, UUID> collectPhasingIn(GameData gameData, UUID activePlayerId) {
        Map<Permanent, UUID> phasingIn = new LinkedHashMap<>();
        Deque<Permanent> pending = new ArrayDeque<>();
        phasedOutList(gameData, activePlayerId).stream()
                .filter(permanent -> !permanent.isPhasedOutIndirectly())
                .filter(permanent -> !isHeldUntilSourceLeaves(gameData, permanent))
                .forEach(permanent -> {
                    phasingIn.put(permanent, activePlayerId);
                    pending.add(permanent);
                });

        while (!pending.isEmpty()) {
            Permanent host = pending.poll();
            gameData.phasedOutPermanents.forEach((controllerId, permanents) -> permanents.stream()
                    .filter(permanent -> host.getId().equals(permanent.getAttachedTo()))
                    .filter(permanent -> !phasingIn.containsKey(permanent))
                    .forEach(permanent -> {
                        phasingIn.put(permanent, controllerId);
                        pending.add(permanent);
                    }));
        }
        return phasingIn;
    }

    private Map<Permanent, UUID> collectSpecificPhasingIn(GameData gameData, Set<UUID> targetIds) {
        Map<Permanent, UUID> phasingIn = new LinkedHashMap<>();
        Deque<Permanent> pending = new ArrayDeque<>();
        gameData.phasedOutPermanents.forEach((controllerId, permanents) ->
                List.copyOf(permanents).stream()
                        .filter(permanent -> targetIds.contains(permanent.getId()))
                        .filter(permanent -> !isHeldUntilEndOfNextTurn(gameData, permanent))
                        .forEach(permanent -> {
                            phasingIn.put(permanent, controllerId);
                            pending.add(permanent);
                        }));

        while (!pending.isEmpty()) {
            Permanent host = pending.poll();
            gameData.phasedOutPermanents.forEach((controllerId, permanents) ->
                    List.copyOf(permanents).stream()
                            .filter(permanent -> host.getId().equals(permanent.getAttachedTo()))
                            .filter(permanent -> !phasingIn.containsKey(permanent))
                            .forEach(permanent -> {
                                phasingIn.put(permanent, controllerId);
                                pending.add(permanent);
                            }));
        }
        return phasingIn;
    }

    private boolean isHeldUntilSourceLeaves(GameData gameData, Permanent permanent) {
        return gameData.hasFloatingEffectOnPermanent(permanent.getId(), PhasedOutHeldEffect.class);
    }

    /** Whether a hold keeps {@code permanent} out through the end of its controller's next turn (Teferi's). */
    private boolean isHeldUntilEndOfNextTurn(GameData gameData, Permanent permanent) {
        return gameData.floatingEffectsOnPermanent(permanent.getId(), PhasedOutHeldEffect.class).stream()
                .anyMatch(held -> held.duration().end() == Duration.End.END_OF_YOUR_NEXT_TURN);
    }

    private void clearSourceLeavePhaseOuts(GameData gameData, Collection<Permanent> permanents) {
        Set<UUID> phasedInIds = permanents.stream().map(Permanent::getId)
                .collect(java.util.stream.Collectors.toSet());
        for (UUID phasedInId : phasedInIds) {
            gameData.floatingEffectsOnPermanent(phasedInId, PhasedOutHeldEffect.class)
                    .forEach(gameData::endFloatingEffect);
        }
        gameData.permanentsPhasedOutBySource.values()
                .forEach(targetIds -> targetIds.removeAll(phasedInIds));
        gameData.permanentsPhasedOutBySource.entrySet()
                .removeIf(entry -> entry.getValue().isEmpty());
    }

    public Permanent findPhasedOutPermanent(GameData gameData, UUID permanentId) {
        return gameData.findPhasedOutPermanent(permanentId);
    }

    private boolean permanentsCantPhaseIn(GameData gameData) {
        return gameQueryService.staticAbilitiesInForce().any(gameData, PermanentsCantPhaseInEffect.class);
    }

    /**
     * The permanents that phase out this untap step: the active player's phased-in permanents with
     * phasing, plus everything attached to them, however deep the attachment chain runs. An object
     * that would phase out both directly and indirectly just phases out indirectly (CR 702.26h),
     * so the indirect flag is set last and wins.
     */
    private Set<Permanent> collectPhasingOut(GameData gameData, UUID activePlayerId) {
        Set<Permanent> phasingOut = new LinkedHashSet<>();
        Deque<Permanent> pending = new ArrayDeque<>();
        List<Permanent> battlefield = gameData.playerBattlefields.get(activePlayerId);
        if (battlefield != null) {
            List.copyOf(battlefield).stream()
                    .filter(permanent -> gameQueryService.hasKeyword(gameData, permanent, Keyword.PHASING))
                    .filter(permanent -> canPhaseOut(gameData, permanent))
                    .forEach(permanent -> {
                        permanent.setPhasedOutIndirectly(false);
                        phasingOut.add(permanent);
                        pending.add(permanent);
                    });
        }

        expandAttachments(gameData, pending, phasingOut);
        return phasingOut;
    }

    /**
     * Every directly phased-out creature under any controller, plus attachments that phased out
     * with them (CR 702.26g). Continuous effects do not apply to phased-out permanents
     * (CR 702.26b), so creature-hood is judged from the permanent's own types and animation flags.
     */
    private Map<Permanent, UUID> collectAllPhasedOutCreaturesPhasingIn(GameData gameData) {
        Map<Permanent, UUID> phasingIn = new LinkedHashMap<>();
        Deque<Permanent> pending = new ArrayDeque<>();
        gameData.phasedOutPermanents.forEach((controllerId, permanents) -> List.copyOf(permanents).stream()
                .filter(permanent -> !permanent.isPhasedOutIndirectly())
                .filter(permanent -> !isHeldUntilEndOfNextTurn(gameData, permanent))
                .filter(permanent -> isPhasedOutCreature(gameData, permanent))
                .forEach(permanent -> {
                    phasingIn.put(permanent, controllerId);
                    pending.add(permanent);
                }));

        while (!pending.isEmpty()) {
            Permanent host = pending.poll();
            gameData.phasedOutPermanents.forEach((controllerId, permanents) -> permanents.stream()
                    .filter(permanent -> host.getId().equals(permanent.getAttachedTo()))
                    .filter(permanent -> !phasingIn.containsKey(permanent))
                    .forEach(permanent -> {
                        phasingIn.put(permanent, controllerId);
                        pending.add(permanent);
                    }));
        }
        return phasingIn;
    }

    /**
     * Every phased-in creature with phasing on any battlefield, plus attachments (CR 702.26g).
     */
    private Set<Permanent> collectAllCreaturesWithPhasingPhasingOut(GameData gameData) {
        Set<Permanent> phasingOut = new LinkedHashSet<>();
        Deque<Permanent> pending = new ArrayDeque<>();
        gameData.forEachBattlefield((controllerId, battlefield) -> List.copyOf(battlefield).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> gameQueryService.hasKeyword(gameData, permanent, Keyword.PHASING))
                .filter(permanent -> canPhaseOut(gameData, permanent))
                .forEach(permanent -> {
                    permanent.setPhasedOutIndirectly(false);
                    phasingOut.add(permanent);
                    pending.add(permanent);
                }));

        expandAttachments(gameData, pending, phasingOut);
        return phasingOut;
    }

    /**
     * Creature check for a phased-out permanent: continuous effects cannot touch it (CR 702.26b/e),
     * so only the object's own types and the animations it already has count.
     */
    private static boolean isPhasedOutCreature(GameData gameData, Permanent permanent) {
        if (permanent.isFaceDown()) {
            return permanent.getFaceDownCardTypes().contains(CardType.CREATURE);
        }
        if (permanent.getCard().hasType(CardType.CREATURE)) {
            return true;
        }
        return gameData.animatedByFloatingEffect(permanent.getId());
    }

    /**
     * Walks the attachment chain down from every permanent in {@code pending}, adding each
     * Aura/Equipment attached to it (however deep) to {@code phasingOut} as an indirect phase-out
     * (CR 702.26g). An object that would phase out both directly and indirectly just phases out
     * indirectly (CR 702.26h), so the indirect flag is set last and wins.
     */
    private void expandAttachments(GameData gameData, Deque<Permanent> pending, Set<Permanent> phasingOut) {
        while (!pending.isEmpty()) {
            Permanent host = pending.poll();
            gameData.forEachBattlefield((controllerId, permanents) -> List.copyOf(permanents).stream()
                    .filter(permanent -> host.getId().equals(permanent.getAttachedTo()))
                    .filter(permanent -> canPhaseOut(gameData, permanent))
                    .filter(permanent -> !phasingOut.contains(permanent) || !permanent.isPhasedOutIndirectly())
                    .forEach(permanent -> {
                        permanent.setPhasedOutIndirectly(true);
                        if (phasingOut.add(permanent)) {
                            pending.add(permanent);
                        }
                    }));
        }
    }

    /**
     * Whether {@code permanent} is currently allowed to phase out: no resolved "it can't phase out" effect is on it
     * (Spatial Binding, until its controller's next upkeep). Such a permanent is skipped by every phasing pass, direct
     * and indirect (CR 702.26g) alike.
     */
    private static boolean canPhaseOut(GameData gameData, Permanent permanent) {
        return !gameData.hasFloatingEffectOnPermanent(permanent.getId(), PreventPhaseOutEffect.class);
    }

    private UUID controllerOf(GameData gameData, Permanent permanent) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null && battlefield.contains(permanent)) {
                return playerId;
            }
        }
        return null;
    }

    private List<Permanent> phasedOutList(GameData gameData, UUID controllerId) {
        return gameData.phasedOutPermanents.computeIfAbsent(controllerId,
                id -> Collections.synchronizedList(new ArrayList<>()));
    }

    private void logPhasing(GameData gameData, UUID activePlayerId,
                            Set<Permanent> phasedIn, Set<Permanent> phasedOut) {
        String playerName = gameData.playerIdToName.get(activePlayerId);
        if (!phasedOut.isEmpty()) {
            GameText names = names(gameData, phasedOut);
            gameLogService.append(gameData, GameLog.builder().text(names).text(" phases out.").build());
            log.info("Game {} - {} phases out during {}'s untap step", gameData.id, names, playerName);
        }
        if (!phasedIn.isEmpty()) {
            GameText names = names(gameData, phasedIn);
            gameLogService.append(gameData, GameLog.builder().text(names).text(" phases in.").build());
            log.info("Game {} - {} phases in during {}'s untap step", gameData.id, names, playerName);
        }
    }

    /** {@code permanents} by name, a face-down one named only to the players who may look at it (CR 708.5). */
    private static GameText names(GameData gameData, Set<Permanent> permanents) {
        return GameText.join(permanents.stream().map(permanent -> FaceDownVisibility.ref(gameData, permanent)).toList(),
                ", ", "");
    }
}
