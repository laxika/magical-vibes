package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.AttackEvent;
import com.github.laxika.magicalvibes.model.rules.DamageRecord;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.model.rules.PastTurns;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Sets up what happened in the turns that have ended ({@link GameData#pastTurns}) without playing them, so "last turn",
 * "during their last turn" and "since your last turn" read it as they read what really happened.
 *
 * <p>When no turn has ended in the test's game yet, last turn is taken to be that of the player who isn't active.
 */
public final class LastTurnFixtures {

    private LastTurnFixtures() {
    }

    /**
     * Ends the turn so far as the active player's and starts the records of another turn: nothing done before is "this
     * turn" any more. The active player and the step stay as they are.
     */
    public static void endTurn(GameData gd) {
        gd.recordTurnEnded();
        gd.beginTurnRecords();
    }

    /** Ends an uneventful turn of {@code playerId}, which is last turn from now on. */
    public static void turnOf(GameData gd, UUID playerId) {
        gd.pastTurns = gd.pastTurns.withEnded(new PastTurns.PastTurn(Set.of(playerId), TurnHistory.EMPTY),
                gd.orderedPlayerIds);
    }

    /** Makes last turn one in which no player cast a spell. */
    public static void noSpellsCast(GameData gd) {
        if (!gd.pastTurns.newestFirst().isEmpty()) {
            replaceLastTurn(gd, withoutCasts(gd.pastTurns.lastTurn(), null));
        }
    }

    /** Makes last turn one in which {@code playerId} cast {@code count} spells, whatever the other players cast. */
    public static void spellsCast(GameData gd, UUID playerId, int count) {
        TurnHistory history = withoutCasts(gd.pastTurns.lastTurn(), playerId);
        for (int i = 0; i < count; i++) {
            Card spell = new Card();
            spell.setName("Last Turn's Spell");
            spell.setType(CardType.SORCERY);
            history = history.append(new SpellEvent.Cast(spell, playerId, Zone.HAND, null), playerId);
        }
        replaceLastTurn(gd, history);
    }

    /** Records that {@code playerId} lost {@code amount} life last turn. */
    public static void lifeLost(GameData gd, UUID playerId, int amount) {
        happened(gd, new LifeEvent.Lost(playerId, amount));
    }

    /** Records that {@code playerId} drew {@code count} cards last turn. */
    public static void cardsDrawn(GameData gd, UUID playerId, int count) {
        for (int i = 1; i <= count; i++) {
            happened(gd, new LibraryEvent.Drew(playerId, null, false, i));
        }
    }

    /** Records that an unrelated source dealt {@code amount} noncombat damage to {@code playerId} last turn. */
    public static void noncombatDamage(GameData gd, UUID playerId, int amount) {
        happened(gd, new DamageRecord(new DamageRecord.Source(UUID.randomUUID(), null, null, null, Set.of(), null, null,
                false, false, false), DamageRecord.Recipient.player(playerId), amount, false, 0));
    }

    /** Records that the permanent {@code source}, controlled by {@code controllerId}, dealt 1 damage last turn. */
    public static void damageBy(GameData gd, Permanent source, UUID controllerId, UUID playerId) {
        happened(gd, new DamageRecord(DamageHistoryFixtures.permanentSource(gd, source, controllerId),
                DamageRecord.Recipient.player(playerId), 1, false, 0));
    }

    /** Records that {@code card} entered the battlefield under {@code controllerId}'s control last turn. */
    public static void entered(GameData gd, UUID controllerId, Card card) {
        happened(gd, new ZoneChangeEvent(card, controllerId, null, Zone.BATTLEFIELD, ZoneChangeCause.OTHER,
                new Permanent(card), controllerId).withEnteredAs(card));
    }

    /** Ends a turn of {@code attackingPlayerId} in which they attacked {@code defendingPlayerId} with {@code attackers}. */
    public static void attacked(GameData gd, UUID attackingPlayerId, UUID defendingPlayerId, Permanent... attackers) {
        List<Permanent> declared = attackers.length > 0 ? List.of(attackers) : List.of(new Permanent(creature()));
        Map<UUID, UUID> targets = new LinkedHashMap<>();
        declared.forEach(attacker -> targets.put(attacker.getId(), defendingPlayerId));
        gd.pastTurns = gd.pastTurns.withEnded(new PastTurns.PastTurn(Set.of(attackingPlayerId),
                TurnHistory.EMPTY.append(new AttackEvent(attackingPlayerId,
                        declared.stream().map(Permanent::getId).toList(), targets, declared, Map.of(), Map.of()),
                        attackingPlayerId)),
                gd.orderedPlayerIds);
    }

    /** Records {@code event} as something that happened last turn. */
    public static void happened(GameData gd, RulesEvent event) {
        TurnHistory lastTurn = gd.pastTurns.lastTurn();
        replaceLastTurn(gd, lastTurn.append(event, lastTurnPlayers(gd).iterator().next()));
    }

    private static TurnHistory withoutCasts(TurnHistory history, UUID playerId) {
        TurnHistory kept = TurnHistory.EMPTY;
        for (TurnHistory.Entry entry : history) {
            if (!(entry.event() instanceof SpellEvent.Cast cast)
                    || playerId != null && !playerId.equals(cast.castingPlayerId())) {
                kept = kept.append(entry.event(), entry.activePlayerId());
            }
        }
        return kept;
    }

    private static void replaceLastTurn(GameData gd, TurnHistory history) {
        List<PastTurns.PastTurn> ended = gd.pastTurns.newestFirst();
        PastTurns turns = PastTurns.NONE;
        for (int i = ended.size() - 1; i > 0; i--) {
            turns = turns.withEnded(ended.get(i), gd.orderedPlayerIds);
        }
        gd.pastTurns = turns.withEnded(new PastTurns.PastTurn(lastTurnPlayers(gd), history), gd.orderedPlayerIds);
    }

    private static Set<UUID> lastTurnPlayers(GameData gd) {
        if (!gd.pastTurns.newestFirst().isEmpty()) {
            return gd.pastTurns.newestFirst().getFirst().activePlayerIds();
        }
        return Set.of(gd.orderedPlayerIds.stream().filter(playerId -> !playerId.equals(gd.activePlayerId)).findFirst()
                .orElse(gd.activePlayerId));
    }

    private static Card creature() {
        Card card = new Card();
        card.setName("Last Turn's Attacker");
        card.setType(CardType.CREATURE);
        return card;
    }
}
