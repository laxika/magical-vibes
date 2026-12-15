package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.DamageRecord;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Sets up damage already dealt this turn in a test game, without dealing it or triggering anything: records
 * {@link DamageRecord}s in the turn history ({@link GameData#turnHistory()}), so "dealt damage this turn" conditions,
 * counts and predicates read them as they read damage really dealt.
 */
public final class DamageHistoryFixtures {

    private DamageHistoryFixtures() {
    }

    /** Records that {@code amount} noncombat damage from an unrelated source was dealt to {@code playerId}. */
    public static void damageToPlayer(GameData gd, UUID playerId, int amount) {
        record(gd, new DamageRecord(anonymousSource(), DamageRecord.Recipient.player(playerId), amount, false, 0));
    }

    /** Records that {@code amount} combat damage from an unrelated creature was dealt to {@code playerId}. */
    public static void combatDamageToPlayer(GameData gd, UUID playerId, int amount) {
        record(gd, new DamageRecord(anonymousSource(), DamageRecord.Recipient.player(playerId), amount, true, 0));
    }

    /** Records that an unrelated source dealt 1 noncombat damage to the creature {@code permanentId}. */
    public static void damageToPermanent(GameData gd, UUID permanentId) {
        damageToPermanent(gd, permanentId, 1);
    }

    /** Records that an unrelated source dealt {@code amount} noncombat damage to the creature {@code permanentId}. */
    public static void damageToPermanent(GameData gd, UUID permanentId, int amount) {
        record(gd, new DamageRecord(anonymousSource(), creature(permanentId, null), amount, false, 0));
    }

    /** Records that an unrelated source dealt 1 damage to the creature {@code permanentId}, 1 of it excess. */
    public static void excessDamageToCreature(GameData gd, UUID permanentId) {
        record(gd, new DamageRecord(anonymousSource(), creature(permanentId, null), 1, false, 1));
    }

    /**
     * Records that the source {@code sourceId} (a permanent's id, or a spell's card id) dealt {@code amount} noncombat
     * damage, to a player that is not in the game.
     */
    public static void damageBySource(GameData gd, UUID sourceId, int amount) {
        DamageRecord.Source source = new DamageRecord.Source(sourceId, sourceId, null, null, Set.of(), null, null,
                false, false, false);
        record(gd, new DamageRecord(source, DamageRecord.Recipient.player(UUID.randomUUID()), amount, false, 0));
    }

    /**
     * Records that the permanent {@code source}, controlled by {@code controllerId}, dealt {@code amount} combat damage
     * to {@code playerId}, with the characteristics its card has now.
     */
    public static void combatDamageToPlayer(GameData gd, Permanent source, UUID controllerId, UUID playerId,
                                            int amount) {
        record(gd, new DamageRecord(permanentSource(gd, source, controllerId), DamageRecord.Recipient.player(playerId),
                amount, true, 0));
    }

    /**
     * Records that a creature with {@code subtypes}, controlled by {@code controllerId}, dealt 1 combat damage to an
     * opponent of {@code controllerId}.
     */
    public static void combatDamageToOpponentBy(GameData gd, UUID controllerId, CardSubtype... subtypes) {
        Card card = new Card();
        card.setName("Damage Source");
        card.setType(CardType.CREATURE);
        card.setSubtypes(List.of(subtypes));
        UUID id = UUID.randomUUID();
        UUID opponentId = gd.orderedPlayerIds.stream().filter(playerId -> !playerId.equals(controllerId))
                .findFirst().orElseThrow();
        record(gd, new DamageRecord(new DamageRecord.Source(id, id, card, card.getName(), Set.of(), controllerId, null,
                false, false, false), DamageRecord.Recipient.player(opponentId), 1, true, 0));
    }

    /**
     * Records that the permanent {@code sourceId} dealt 1 damage to {@code playerId}, combat damage when
     * {@code combat}.
     */
    public static void damageBySourceToPlayer(GameData gd, UUID sourceId, UUID playerId, boolean combat) {
        DamageRecord.Source source = new DamageRecord.Source(sourceId, sourceId, null, null, Set.of(), null, null,
                false, false, false);
        record(gd, new DamageRecord(source, DamageRecord.Recipient.player(playerId), 1, combat, 0));
    }

    /**
     * Records that the creature {@code sourceId}, controlled by {@code controllerId} and a commander when
     * {@code commander}, dealt 1 combat damage to {@code playerId}.
     */
    public static void combatDamageToPlayerBySource(GameData gd, UUID sourceId, UUID controllerId, UUID playerId,
                                                    boolean commander) {
        Card card = new Card();
        card.setName("Damage Source");
        card.setType(CardType.CREATURE);
        record(gd, new DamageRecord(new DamageRecord.Source(sourceId, sourceId, card, card.getName(), Set.of(),
                controllerId, null, false, false, commander), DamageRecord.Recipient.player(playerId), 1, true, 0));
    }

    /**
     * Records that a changeling creature (every subtype), controlled by {@code controllerId}, dealt 1 combat damage to
     * an opponent of {@code controllerId}.
     */
    public static void changelingCombatDamageToOpponent(GameData gd, UUID controllerId) {
        combatDamageToOpponentBy(gd, controllerId, CardSubtype.values());
    }

    /** Records that the permanent {@code sourceId} dealt 1 noncombat damage to the creature {@code creature}. */
    public static void damageToCreatureBy(GameData gd, UUID sourceId, Permanent creature) {
        DamageRecord.Source source = new DamageRecord.Source(sourceId, sourceId, null, null, Set.of(), null, null,
                false, false, false);
        record(gd, new DamageRecord(source, new DamageRecord.Recipient(null, creature.getId(),
                creature.getCard().getId(), gd.findControllerOf(creature.getId()), true, false), 1, false, 0));
    }

    /**
     * Records that the source {@code sourceId} (a permanent's id, or a spell's card id) dealt {@code amount} noncombat
     * damage to the creature {@code permanentId}.
     */
    public static void damageToPermanentBy(GameData gd, UUID sourceId, UUID permanentId, int amount) {
        DamageRecord.Source source = new DamageRecord.Source(sourceId, null, null, null, Set.of(), null, null,
                false, false, false);
        record(gd, new DamageRecord(source, creature(permanentId, null), amount, false, 0));
    }

    /** Records {@code damage} as dealt earlier this turn, after everything already recorded. */
    public static void record(GameData gd, DamageRecord damage) {
        // What already happened comes first: drained, it precedes this.
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(damage);
    }

    /** The permanent {@code source} as a damage source, controlled by {@code controllerId}. */
    public static DamageRecord.Source permanentSource(GameData gd, Permanent source, UUID controllerId) {
        Card card = source.getCard();
        boolean commander = source.getOriginalCard() != null && gd.isCommander(source.getOriginalCard().getId());
        return new DamageRecord.Source(source.getId(), source.getId(), card, card.getName(),
                gd.colorsOf(card), controllerId, null, false, false,
                commander);
    }

    /** A legendary creature card, for a source a "legendary creature dealt combat damage" check reads. */
    public static Card legendaryCreature() {
        Card card = new Card();
        card.setName("Legendary Damage Source");
        card.setType(CardType.CREATURE);
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        return card;
    }

    private static DamageRecord.Source anonymousSource() {
        return new DamageRecord.Source(UUID.randomUUID(), null, null, null, Set.of(), null, null, false, false, false);
    }

    private static DamageRecord.Recipient creature(UUID permanentId, UUID controllerId) {
        return new DamageRecord.Recipient(null, permanentId, null, controllerId, true, false);
    }
}
