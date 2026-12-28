package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.AttackEvent;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.BlockEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Sets up the attacks, blocks and activations that already happened this turn: records them in the turn history
 * ({@link GameData#turnHistory()}) without matching them against triggers, so "if you attacked this turn", "a
 * creature that blocked this turn" and "if you activated an equip ability this turn" read them as they read real ones.
 */
public final class CombatHistoryFixtures {

    private CombatHistoryFixtures() {
    }

    /** The players the creature {@code attackerId} attacked in {@code history}, in the order it attacked them. */
    public static Set<UUID> playersAttackedBy(TurnHistory history, UUID attackerId) {
        return AttackHistory.attacksOf(history, attackerId).filter(AttackHistory.Attack::attackedPlayer)
                .map(AttackHistory.Attack::targetId).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Records that {@code attackingPlayerId} attacked their opponent with a stand-in creature this turn. */
    public static AttackEvent attacked(GameData gd, UUID attackingPlayerId) {
        return attackedWithCreatures(gd, attackingPlayerId, 1);
    }

    /** Records that {@code attackingPlayerId} attacked their opponent with {@code count} stand-in creatures. */
    public static AttackEvent attackedWithCreatures(GameData gd, UUID attackingPlayerId, int count) {
        List<Permanent> attackers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            attackers.add(new Permanent(standInCreature()));
        }
        return attackedWith(gd, attackingPlayerId, attackers.toArray(Permanent[]::new));
    }

    /**
     * Records that {@code attackingPlayerId} attacked their opponent with {@code attackers}, each declared as it is
     * now (its card's printed characteristics).
     */
    public static AttackEvent attackedWith(GameData gd, UUID attackingPlayerId, Permanent... attackers) {
        return attackedPlayerWith(gd, attackingPlayerId, opponentOf(gd, attackingPlayerId), attackers);
    }

    /** Records that {@code attacker}'s controller attacked their opponent with it this turn. */
    public static AttackEvent creatureAttacked(GameData gd, Permanent attacker) {
        return attackedWith(gd, gd.findControllerOf(attacker), attacker);
    }

    /**
     * Records that {@code attackingPlayerId} attacked the player {@code defendingPlayerId} with {@code attackers},
     * each declared as it is now.
     */
    public static AttackEvent attackedPlayerWith(GameData gd, UUID attackingPlayerId, UUID defendingPlayerId,
                                                 Permanent... attackers) {
        List<UUID> attackerIds = new ArrayList<>();
        Map<UUID, UUID> targets = new LinkedHashMap<>();
        List<Permanent> declared = new ArrayList<>();
        for (Permanent attacker : attackers) {
            attackerIds.add(attacker.getId());
            targets.put(attacker.getId(), defendingPlayerId);
            declared.add(new Permanent(attacker));
        }
        return record(gd, new AttackEvent(attackingPlayerId, attackerIds, targets, declared, Map.of(), Map.of()));
    }

    /** Records that {@code attackingPlayerId} attacked their opponent with the permanents {@code attackerIds}. */
    public static AttackEvent attackedWithIds(GameData gd, UUID attackingPlayerId, UUID... attackerIds) {
        UUID defendingPlayerId = opponentOf(gd, attackingPlayerId);
        Map<UUID, UUID> targets = new LinkedHashMap<>();
        for (UUID attackerId : attackerIds) {
            targets.put(attackerId, defendingPlayerId);
        }
        return record(gd, new AttackEvent(attackingPlayerId, List.of(attackerIds), targets, List.of(), Map.of(),
                Map.of()));
    }

    /**
     * Records that {@code blocker}, controlled by {@code blockingPlayerId}, was declared blocking {@code attacker},
     * controlled by {@code attackingPlayerId}.
     */
    public static BlockEvent blocked(GameData gd, Permanent blocker, UUID blockingPlayerId, Permanent attacker,
                                     UUID attackingPlayerId) {
        return record(gd, new BlockEvent(BlockEvent.Kind.DECLARED, attackingPlayerId, blockingPlayerId,
                List.of(new BlockEvent.Block(blocker.getId(), attacker.getId())), List.of(attacker.getId()),
                List.of(), true, false));
    }

    /** Whether an effect made {@code attacker} blocked with no creature blocking it this turn, also after combat ended. */
    public static boolean madeBlockedByAnEffect(GameData gd, Permanent attacker) {
        return gd.turnHistory().events(BlockEvent.class)
                .anyMatch(event -> event.kind() == BlockEvent.Kind.WITHOUT_BLOCKERS
                        && event.blockedAttackerIds().contains(attacker.getId()));
    }

    /**
     * Records that {@code playerId} activated {@code ability}, an ability of an artifact if {@code artifactSource},
     * this turn.
     */
    public static SpellEvent.Activated activated(GameData gd, UUID playerId, ActivatedAbility ability,
                                                 boolean artifactSource) {
        return record(gd, new SpellEvent.Activated(playerId, null, ability, null, playerId, false, 0, 0, 0,
                artifactSource));
    }

    /** Records that {@code playerId}, who controls {@code permanent}, activated its {@code ability} this turn. */
    public static SpellEvent.Activated activated(GameData gd, UUID playerId, Permanent permanent,
                                                 ActivatedAbility ability) {
        return record(gd, new SpellEvent.Activated(playerId, null, ability, permanent, playerId, false, 0, 0));
    }

    /**
     * Records that {@code playerId}, who controls {@code permanent}, activated an ability of it this turn, tapping {@code
     * tapped} to pay its cost.
     */
    public static SpellEvent.Activated activatedByTapping(GameData gd, UUID playerId, Permanent permanent,
                                                          Permanent tapped) {
        return record(gd, new SpellEvent.Activated(playerId, null, null, permanent, playerId, false, 0, 0, 0, false,
                Set.of(tapped.getId())));
    }

    /** Records that {@code blocker} was declared as a blocker this turn, blocking a stand-in attacker of its opponent's. */
    public static BlockEvent creatureBlocked(GameData gd, Permanent blocker) {
        UUID blockingPlayerId = gd.findControllerOf(blocker);
        return blocked(gd, blocker, blockingPlayerId, new Permanent(standInCreature()), opponentOf(gd, blockingPlayerId));
    }

    private static <T extends RulesEvent> T record(GameData gd, T event) {
        // What already happened comes first: drained, it precedes this.
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(event);
        return event;
    }

    private static UUID opponentOf(GameData gd, UUID playerId) {
        return gd.orderedPlayerIds.stream().filter(id -> !id.equals(playerId)).findFirst().orElse(null);
    }

    private static Card standInCreature() {
        Card card = new Card();
        card.setName("Attacking Creature");
        card.setType(CardType.CREATURE);
        card.setPower(1);
        card.setToughness(1);
        return card;
    }
}
