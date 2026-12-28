package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The positions an AI activated its abilities from in the current step, so that it doesn't activate one again from the
 * same position: an ability that costs nothing and changed nothing (Illusionary Mask with X 0 and no creature card to
 * cast) looks as good as it did before, and the turn would never end. These activations were made and resolved; one the
 * engine refused is given up instead ({@link AiDecisionEngine#giveUpAbility}), whatever changes on the way.
 */
final class ActivationMemory {

    private final Set<Activation> activations = new HashSet<>();
    private Moment moment;

    /** Remembers that the ability at {@code abilityIndex} of a permanent was activated from {@code before}. */
    void remember(UUID permanentId, int abilityIndex, Position before) {
        if (!before.moment().equals(moment)) {
            activations.clear();
            moment = before.moment();
        }
        activations.add(new Activation(permanentId, abilityIndex, before));
    }

    /** Whether nothing was activated yet in the step {@code gameData} is in, so there is no position to compare. */
    boolean isEmpty(GameData gameData) {
        return activations.isEmpty() || !Moment.of(gameData).equals(moment);
    }

    /** Whether the ability at {@code abilityIndex} of a permanent was already activated from {@code now} in this step. */
    boolean wasActivatedFrom(UUID permanentId, int abilityIndex, Position now) {
        return activations.contains(new Activation(permanentId, abilityIndex, now));
    }

    private record Activation(UUID permanentId, int abilityIndex, Position before) {
    }

    private record Moment(int turn, TurnStep step) {

        static Moment of(GameData gameData) {
            return new Moment(gameData.turnNumber, gameData.currentStep);
        }
    }

    /**
     * What an activation can change: each player's life, mana, hand, library size, graveyard and exile, each permanent
     * with its controller, number of counters, damage, power and toughness and whether it is tapped, and how many continuous
     * effects there are. The stack is left out, or the ability itself waiting there would be a change. An ability that
     * changes only something else is activated once from a position, and again when anything here has changed.
     */
    record Position(Moment moment, Map<UUID, PlayerPosition> players, List<PermanentPosition> permanents,
                    int continuousEffects) {

        static Position of(GameData gameData, GameQueryService gameQueryService) {
            return gameQueryService.withQueryScope(gameData, () -> {
                Map<UUID, PlayerPosition> players = new HashMap<>();
                for (UUID playerId : gameData.orderedPlayerIds) {
                    players.put(playerId, new PlayerPosition(gameData.getLife(playerId),
                            gameData.playerManaPools.get(playerId).getAllManaTotals(),
                            ids(gameData.playerHands.get(playerId)), gameData.playerDecks.get(playerId).size(),
                            ids(gameData.playerGraveyards.get(playerId)),
                            ids(gameData.getPlayerExiledCards(playerId))));
                }
                List<PermanentPosition> permanents = new ArrayList<>();
                gameData.forEachPermanent((controllerId, permanent) -> {
                    boolean creature = gameQueryService.isCreature(gameData, permanent);
                    permanents.add(new PermanentPosition(permanent.getId(), controllerId, permanent.isTapped(),
                            permanent.getTotalCounterCount(), permanent.getMarkedDamage(),
                            creature ? gameQueryService.getEffectivePower(gameData, permanent) : 0,
                            creature ? gameQueryService.getEffectiveToughness(gameData, permanent) : 0));
                });
                return new Position(Moment.of(gameData), players, permanents, gameData.floatingEffects.size());
            });
        }

        private static List<UUID> ids(List<Card> cards) {
            return cards == null ? List.of() : cards.stream().map(Card::getId).toList();
        }
    }

    record PlayerPosition(int life, Map<ManaColor, Integer> mana, List<UUID> hand, int librarySize,
                          List<UUID> graveyard, List<UUID> exile) {
    }

    record PermanentPosition(UUID id, UUID controllerId, boolean tapped, int counters, int damage,
                             int power, int toughness) {
    }
}
