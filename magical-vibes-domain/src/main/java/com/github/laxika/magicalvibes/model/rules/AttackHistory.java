package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Permanent;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The attacks a {@link TurnHistory} records: each declaration of attackers ({@link AttackEvent}), one per combat phase
 * in which a player declared any (CR 508.1). A creature put onto the battlefield attacking was never declared as an
 * attacker, so it never attacked (CR 508.4) and is not here.
 *
 * <p>An attacker's characteristics and controller are read as it was declared ({@link AttackEvent#declared}), and an
 * attacked planeswalker's or battle's as the attackers were declared ({@link AttackEvent#attackedPermanents}), so a
 * later change of control or type, or the attacker leaving the battlefield, does not undo the attack.
 */
public final class AttackHistory {

    /** How many times each creature was declared as an attacker. */
    private static final TurnHistory.Fold<Map<UUID, Integer>> TIMES_ATTACKED = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, Integer> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, Integer> copy(Map<UUID, Integer> answer) {
            return new HashMap<>(answer);
        }

        @Override
        public void add(Map<UUID, Integer> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof AttackEvent declaration) {
                declaration.attackerIds().forEach(attackerId -> answer.merge(attackerId, 1, Integer::sum));
            }
        }
    };

    /** The players who attacked each player itself, by the player attacked. */
    private static final TurnHistory.Fold<Map<UUID, Set<UUID>>> ATTACKING_PLAYERS = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, Set<UUID>> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, Set<UUID>> copy(Map<UUID, Set<UUID>> answer) {
            Map<UUID, Set<UUID>> copy = new HashMap<>();
            answer.forEach((attackedId, attackingIds) -> copy.put(attackedId, new LinkedHashSet<>(attackingIds)));
            return copy;
        }

        @Override
        public void add(Map<UUID, Set<UUID>> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof AttackEvent declaration) {
                attacksOf(declaration).filter(Attack::attackedPlayer).forEach(attack ->
                        answer.computeIfAbsent(attack.targetId(), ignored -> new LinkedHashSet<>())
                                .add(attack.attackingPlayerId()));
            }
        }
    };

    private AttackHistory() {
    }

    /**
     * One creature declared as an attacker.
     *
     * @param attackingPlayerId the player who declared it
     * @param attackerId        the attacking creature
     * @param targetId          the player, planeswalker or battle it attacked
     * @param declared          the creature as it was declared, or {@code null} if the declaration has no snapshot of it
     * @param attackedPermanent the planeswalker or battle it attacked, or {@code null} if it attacked a player
     */
    public record Attack(UUID attackingPlayerId, UUID attackerId, UUID targetId, Permanent declared,
                         AttackEvent.AttackedPermanent attackedPermanent) {

        /** Whether it attacked a player, not a planeswalker or battle. */
        public boolean attackedPlayer() {
            return targetId != null && attackedPermanent == null;
        }

        /** Whether it attacked {@code playerId} itself. */
        public boolean attackedPlayer(UUID playerId) {
            return attackedPlayer() && targetId.equals(playerId);
        }

        /** Whether it attacked {@code playerId} or a planeswalker {@code playerId} controlled. */
        public boolean attackedPlayerOrPlaneswalkerOf(UUID playerId) {
            return attackedPlayer(playerId) || (attackedPermanent != null && attackedPermanent.planeswalker()
                    && Objects.equals(attackedPermanent.controllerId(), playerId));
        }

        /** Whether it attacked a battle. */
        public boolean attackedBattle() {
            return attackedPermanent != null && attackedPermanent.battle();
        }
    }

    /** The declarations of attackers, oldest first. */
    public static Stream<AttackEvent> declarations(TurnHistory history) {
        return history.events(AttackEvent.class);
    }

    /** The declarations of attackers {@code playerId} made, oldest first. */
    public static Stream<AttackEvent> declarationsBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Stream.empty();
        }
        return declarations(history).filter(declaration -> playerId.equals(declaration.attackingPlayerId()));
    }

    /** Whether {@code playerId} declared attackers ("if you attacked this turn", raid). */
    public static boolean attacked(TurnHistory history, UUID playerId) {
        return declarationsBy(history, playerId).findAny().isPresent();
    }

    /** Every creature declared as an attacker, one per declaration it was in, oldest first. */
    public static Stream<Attack> attacks(TurnHistory history) {
        return declarations(history).flatMap(AttackHistory::attacksOf);
    }

    /** The creatures {@code playerId} declared as attackers, one per declaration, oldest first. */
    public static Stream<Attack> attacksBy(TurnHistory history, UUID playerId) {
        return declarationsBy(history, playerId).flatMap(AttackHistory::attacksOf);
    }

    /** The attacks of {@code attackerId}, one per declaration it was in, oldest first. */
    public static Stream<Attack> attacksOf(TurnHistory history, UUID attackerId) {
        if (attackerId == null) {
            return Stream.empty();
        }
        return attacks(history).filter(attack -> attackerId.equals(attack.attackerId()));
    }

    /** Whether {@code attackerId} was declared as an attacker. */
    public static boolean creatureAttacked(TurnHistory history, UUID attackerId) {
        return timesAttacked(history, attackerId) > 0;
    }

    /** How many times {@code attackerId} was declared as an attacker, once per combat it attacked in. */
    public static int timesAttacked(TurnHistory history, UUID attackerId) {
        return attackerId == null ? 0 : history.fold(TIMES_ATTACKED).getOrDefault(attackerId, 0);
    }

    /** The distinct creatures {@code playerId} attacked with: one that attacked in two combats counts once. */
    public static Set<UUID> creaturesAttackedWith(TurnHistory history, UUID playerId) {
        return attacksBy(history, playerId).map(Attack::attackerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The distinct creatures {@code playerId} attacked with whose declared snapshot matches {@code filter}. */
    public static Set<UUID> creaturesAttackedWith(TurnHistory history, UUID playerId, Predicate<Permanent> filter) {
        return attacksBy(history, playerId)
                .filter(attack -> attack.declared() != null && filter.test(attack.declared()))
                .map(Attack::attackerId).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * How many attackers {@code playerId} declared whose declared snapshot matches {@code filter}, counted once per
     * declaration.
     */
    public static int countAttackersDeclaredBy(TurnHistory history, UUID playerId, Predicate<Permanent> filter) {
        return (int) attacksBy(history, playerId)
                .filter(attack -> attack.declared() != null && filter.test(attack.declared())).count();
    }

    /** Whether {@code playerId} attacked with a creature whose declared snapshot matches {@code filter}. */
    public static boolean attackedWith(TurnHistory history, UUID playerId, Predicate<Permanent> filter) {
        return countAttackersDeclaredBy(history, playerId, filter) > 0;
    }

    /** The players {@code attackerId} attacked itself; attacking a planeswalker its controller controls isn't one. */
    public static Set<UUID> playersAttackedBy(TurnHistory history, UUID attackerId) {
        return attacksOf(history, attackerId).filter(Attack::attackedPlayer).map(Attack::targetId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Whether {@code attackerId} attacked the player {@code playerId}. */
    public static boolean attackedPlayer(TurnHistory history, UUID attackerId, UUID playerId) {
        return playerId != null && attacksOf(history, attackerId).anyMatch(attack -> attack.attackedPlayer(playerId));
    }

    /** Whether {@code attackerId} attacked a battle. */
    public static boolean attackedBattle(TurnHistory history, UUID attackerId) {
        return attacksOf(history, attackerId).anyMatch(Attack::attackedBattle);
    }

    /** The players who attacked the player {@code defendingPlayerId} itself with a creature. */
    public static Set<UUID> playersWhoAttackedPlayer(TurnHistory history, UUID defendingPlayerId) {
        return defendingPlayerId == null ? Set.of() : Collections.unmodifiableSet(
                history.fold(ATTACKING_PLAYERS).getOrDefault(defendingPlayerId, Set.of()));
    }

    /** The players who attacked {@code defendingPlayerId} or a planeswalker that player controlled. */
    public static Set<UUID> playersWhoAttackedPlayerOrPlaneswalker(TurnHistory history, UUID defendingPlayerId) {
        return attacks(history).filter(attack -> attack.attackedPlayerOrPlaneswalkerOf(defendingPlayerId))
                .map(Attack::attackingPlayerId).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * Whether {@code attackingPlayerId} attacked the player {@code defendingPlayerId} with a creature whose declared
     * snapshot matches {@code filter}.
     */
    public static boolean playerAttackedWith(TurnHistory history, UUID defendingPlayerId, UUID attackingPlayerId,
                                             Predicate<Permanent> filter) {
        return attacksBy(history, attackingPlayerId)
                .anyMatch(attack -> attack.attackedPlayer(defendingPlayerId) && attack.declared() != null
                        && filter.test(attack.declared()));
    }

    private static Stream<Attack> attacksOf(AttackEvent declaration) {
        List<UUID> attackerIds = declaration.attackerIds();
        return IntStream.range(0, attackerIds.size()).mapToObj(index -> {
            UUID attackerId = attackerIds.get(index);
            UUID targetId = declaration.attackTargets().get(attackerId);
            return new Attack(declaration.attackingPlayerId(), attackerId, targetId,
                    declaredSnapshot(declaration, index, attackerId),
                    targetId == null ? null : declaration.attackedPermanents().get(targetId));
        });
    }

    private static Permanent declaredSnapshot(AttackEvent declaration, int index, UUID attackerId) {
        List<Permanent> declared = declaration.declared();
        if (index < declared.size() && attackerId.equals(declared.get(index).getId())) {
            return declared.get(index);
        }
        return declared.stream().filter(snapshot -> attackerId.equals(snapshot.getId())).findFirst().orElse(null);
    }
}
