package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Permanent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * A player declared attackers (CR 508.1): the event "whenever this creature attacks", "whenever you attack" and the
 * other attack abilities trigger on (CR 508.3a). One declaration is one occurrence (CR 603.2c).
 *
 * @param attackingPlayerId  the player who declared the attackers
 * @param attackerIds        the creatures declared as attackers, in declaration order
 * @param attackTargets      what each attacker attacks: a player, planeswalker or battle
 * @param declared           each attacker as it was declared, in the order of {@code attackerIds}, for "those
 *                           creatures" and "their total power": its effective types, supertypes and subtypes (every
 *                           creature type for a changeling) and its power
 * @param enlisted           for each attacker that enlisted a creature as it attacked (CR 702.154a), that creature
 * @param attackedPermanents each attack target that is a permanent, as it was as the attackers were declared; an
 *                           attack target not in it is a player
 */
public record AttackEvent(UUID attackingPlayerId, List<UUID> attackerIds, Map<UUID, UUID> attackTargets,
                          List<Permanent> declared, Map<UUID, UUID> enlisted,
                          Map<UUID, AttackedPermanent> attackedPermanents) implements RulesEvent {

    public AttackEvent {
        Objects.requireNonNull(attackingPlayerId, "attackingPlayerId");
        attackerIds = List.copyOf(attackerIds);
        attackTargets = new LinkedHashMap<>(attackTargets);
        declared = List.copyOf(declared);
        enlisted = new LinkedHashMap<>(enlisted);
        attackedPermanents = Map.copyOf(attackedPermanents);
    }

    /**
     * A planeswalker or battle being attacked, as the attackers were declared.
     *
     * @param controllerId its controller, or {@code null} if it was not found
     * @param planeswalker whether it was a planeswalker
     * @param battle       whether it was a battle
     */
    public record AttackedPermanent(UUID controllerId, boolean planeswalker, boolean battle) {
    }

    /** Whether {@code attackerId} attacked a player, not a planeswalker or battle. */
    public boolean attacksPlayer(UUID attackerId) {
        UUID target = attackTargets.get(attackerId);
        return target != null && !attackedPermanents.containsKey(target);
    }

    @Override
    public AttackEvent deepCopy() {
        return new AttackEvent(attackingPlayerId, attackerIds, attackTargets,
                declared.stream().map(Permanent::new).toList(), enlisted, attackedPermanents);
    }
}
