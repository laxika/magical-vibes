package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What happened "this combat", as a {@link TurnHistory} records it: since the latest combat phase began, and nothing once
 * it ended. A turn with several combat phases starts over with each.
 */
public final class CombatHistory {

    /** What happened in one combat phase. */
    private static final class Combat {

        private boolean inPhase;
        private final Set<UUID> attackers = new HashSet<>();
        private final Set<UUID> enlisters = new HashSet<>();
        private final Set<UUID> attackedPlayers = new HashSet<>();
        private final Map<UUID, Set<UUID>> attackersByBlocker = new HashMap<>();
        private final Map<UUID, Set<UUID>> opponents = new HashMap<>();
        private final Map<UUID, Set<UUID>> damagedPlayersBySource = new HashMap<>();
        private final Map<UUID, Set<UUID>> graveyardArrivals = new HashMap<>();

        private void clear(boolean phaseBegins) {
            inPhase = phaseBegins;
            attackers.clear();
            enlisters.clear();
            attackedPlayers.clear();
            attackersByBlocker.clear();
            opponents.clear();
            damagedPlayersBySource.clear();
            graveyardArrivals.clear();
        }
    }

    private static final TurnHistory.Fold<Combat> COMBAT = new TurnHistory.Fold<>() {
        @Override
        public Combat empty() {
            return new Combat();
        }

        @Override
        public Combat copy(Combat answer) {
            Combat copy = new Combat();
            copy.inPhase = answer.inPhase;
            copy.attackers.addAll(answer.attackers);
            copy.enlisters.addAll(answer.enlisters);
            copy.attackedPlayers.addAll(answer.attackedPlayers);
            copyInto(answer.attackersByBlocker, copy.attackersByBlocker);
            copyInto(answer.opponents, copy.opponents);
            copyInto(answer.damagedPlayersBySource, copy.damagedPlayersBySource);
            copyInto(answer.graveyardArrivals, copy.graveyardArrivals);
            return copy;
        }

        @Override
        public void add(Combat answer, TurnHistory.Entry entry) {
            switch (entry.event()) {
                case StepEvent step when step.moment() == StepTrigger.Moment.BEGINNING_OF_COMBAT -> answer.clear(true);
                case TurnEvent.StepEnded ended when ended.step() == TurnStep.END_OF_COMBAT -> answer.clear(false);
                case AttackEvent attack -> {
                    answer.attackers.addAll(attack.attackerIds());
                    answer.enlisters.addAll(attack.enlisted().keySet());
                    attack.attackerIds().stream().filter(attack::attacksPlayer)
                            .forEach(attackerId -> answer.attackedPlayers.add(attack.attackTargets().get(attackerId)));
                }
                case BlockEvent block -> block.blocks().forEach(pair -> {
                    if (block.kind() != BlockEvent.Kind.ENTERED_BLOCKING) {
                        put(answer.attackersByBlocker, pair.blockerId(), pair.attackerId());
                    }
                    put(answer.opponents, pair.blockerId(), pair.attackerId());
                    put(answer.opponents, pair.attackerId(), pair.blockerId());
                });
                case DamageRecord damage when damage.combat() && damage.recipient().isPlayer() ->
                        put(answer.damagedPlayersBySource, damage.source().id(), damage.recipient().playerId());
                case ZoneChangeEvent move when answer.inPhase && move.to() == Zone.GRAVEYARD ->
                        put(answer.graveyardArrivals, move.ownerId(), move.card().getId());
                default -> {
                }
            }
        }
    };

    private CombatHistory() {
    }

    /** How many creatures were declared as attackers. */
    public static int attackerCount(TurnHistory history) {
        return history.fold(COMBAT).attackers.size();
    }

    /** Whether {@code creatureId} was declared as an attacker; one put into combat attacking wasn't (CR 508.4). */
    public static boolean attacked(TurnHistory history, UUID creatureId) {
        return history.fold(COMBAT).attackers.contains(creatureId);
    }

    /** Whether a creature was declared as an attacker attacking the player {@code playerId} (CR 508.6). */
    public static boolean playerWasAttacked(TurnHistory history, UUID playerId) {
        return history.fold(COMBAT).attackedPlayers.contains(playerId);
    }

    /** Whether {@code creatureId} enlisted a creature as it attacked. */
    public static boolean enlisted(TurnHistory history, UUID creatureId) {
        return history.fold(COMBAT).enlisters.contains(creatureId);
    }

    /** Whether {@code creatureId} blocked a creature; one put onto the battlefield blocking didn't (CR 509.4). */
    public static boolean blocked(TurnHistory history, UUID creatureId) {
        return history.fold(COMBAT).attackersByBlocker.containsKey(creatureId);
    }

    /**
     * The attacking creatures {@code blockerId} blocked, in the order it blocked them; none when it was put onto the
     * battlefield blocking (CR 509.4).
     */
    public static Set<UUID> attackersBlockedBy(TurnHistory history, UUID blockerId) {
        return ids(history.fold(COMBAT).attackersByBlocker, blockerId);
    }

    /** The creatures {@code creatureId} blocked or was blocked by, in the order of the blocks. */
    public static Set<UUID> opponents(TurnHistory history, UUID creatureId) {
        return ids(history.fold(COMBAT).opponents, creatureId);
    }

    /** The players the source {@code sourceId} dealt combat damage to. */
    public static Set<UUID> playersDealtCombatDamageBy(TurnHistory history, UUID sourceId) {
        return ids(history.fold(COMBAT).damagedPlayersBySource, sourceId);
    }

    /** Whether the card {@code cardId} was put into {@code ownerId}'s graveyard. */
    public static boolean putIntoGraveyard(TurnHistory history, UUID ownerId, UUID cardId) {
        return ids(history.fold(COMBAT).graveyardArrivals, ownerId).contains(cardId);
    }

    private static Set<UUID> ids(Map<UUID, Set<UUID>> idsByKey, UUID key) {
        Set<UUID> ids = idsByKey.get(key);
        return ids == null ? Set.of() : Collections.unmodifiableSet(ids);
    }

    private static void put(Map<UUID, Set<UUID>> idsByKey, UUID key, UUID id) {
        idsByKey.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(id);
    }

    private static void copyInto(Map<UUID, Set<UUID>> from, Map<UUID, Set<UUID>> to) {
        from.forEach((key, ids) -> to.put(key, new LinkedHashSet<>(ids)));
    }
}
