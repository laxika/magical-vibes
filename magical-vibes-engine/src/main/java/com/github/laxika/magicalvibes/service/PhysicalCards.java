package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.replacement.HeldMove;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The cards that are involved in a game, wherever they are, for what takes all of them out of it: a subgame that ends
 * (CR 730.5) and a game that is restarted (CR 728.2).
 */
public final class PhysicalCards {

    private PhysicalCards() {
    }

    /**
     * The cards of {@code game} by id: those in a library, a hand, a graveyard, exile or the ante, every card that represents a
     * permanent, a phased-out one included, the spells on the stack and the one whose resolution waits, and the cards
     * held outside every zone. Tokens and copies are no cards; those of the command zone and outside the game are not
     * among them. Their order is fixed, as they are shuffled next and a shuffle follows from the game's seed.
     */
    public static Map<UUID, Card> collect(GameData game) {
        Map<UUID, Card> cards = new LinkedHashMap<>();
        Consumer<Card> add = card -> {
            if (card != null && !card.isToken()) cards.putIfAbsent(card.getId(), card);
        };
        game.subgameCards.values().forEach(add);
        game.orderedPlayerIds.forEach(player -> game.playerDecks.getOrDefault(player, List.of()).forEach(add));
        game.orderedPlayerIds.forEach(player -> game.playerHands.getOrDefault(player, List.of()).forEach(add));
        game.orderedPlayerIds.forEach(player -> game.playerGraveyards.getOrDefault(player, List.of()).forEach(add));
        game.orderedPlayerIds.forEach(owner -> exiledOrAnted(game, owner).forEach(add));
        for (var zones : List.of(game.playerBattlefields, game.phasedOutPermanents)) {
            game.orderedPlayerIds.forEach(player -> zones.getOrDefault(player, List.of())
                    .forEach(permanent -> permanent.cardsLeavingBattlefield().forEach(add)));
        }
        game.stack.forEach(entry -> addSpell(entry, add));
        if (game.pendingEffectResolutionEntry != null) addSpell(game.pendingEffectResolutionEntry, add);
        game.heldMoves.forEach(held -> held.cards().forEach(add));
        game.playerSideboards.values().forEach(zone -> zone.forEach(card -> cards.remove(card.getId())));
        game.playerCommandZones.values().forEach(zone -> zone.forEach(card -> cards.remove(card.getId())));
        return cards;
    }

    /** The cards {@code owner} has in exile or in the ante zone, which the exile list holds too. */
    private static List<Card> exiledOrAnted(GameData game, UUID owner) {
        return game.exiledCards.stream().filter(exiled -> owner.equals(exiled.ownerId())).map(ExiledCardEntry::card).toList();
    }

    private static void addSpell(StackEntry entry, Consumer<Card> add) {
        if (!entry.isCopy() && !entry.isSpellMovedDuringResolution()
                && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY) add.accept(entry.getPhysicalCard());
    }

    /** The owner of {@code card} by the zone it is in, for a card that isn't stamped with one. */
    public static UUID ownerByZone(GameData game, Card card) {
        for (UUID player : game.orderedPlayerIds) {
            if (game.playerDecks.getOrDefault(player, List.of()).contains(card)
                    || game.playerHands.getOrDefault(player, List.of()).contains(card)
                    || game.playerGraveyards.getOrDefault(player, List.of()).contains(card)
                    || exiledOrAnted(game, player).contains(card)) return player;
        }
        for (var zone : Stream.concat(game.playerBattlefields.entrySet().stream(),
                game.phasedOutPermanents.entrySet().stream()).toList()) {
            for (Permanent permanent : zone.getValue()) {
                if (permanent.cardsLeavingBattlefield().contains(card)) return game.stolenCreatures.getOrDefault(permanent.getId(), zone.getKey());
            }
        }
        for (HeldMove held : game.heldMoves) if (held.cards().contains(card)) return held.ownerId();
        for (StackEntry entry : game.stack) if (entry.getPhysicalCard() == card) return entry.getOwnerId();
        if (game.pendingEffectResolutionEntry != null && game.pendingEffectResolutionEntry.getPhysicalCard() == card)
            return game.pendingEffectResolutionEntry.getOwnerId();
        throw new IllegalStateException("No owner for a card of the game");
    }
}
