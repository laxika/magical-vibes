package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the choice of one card ({@link PendingInteraction.HandCardPick}) does. Each record is answered by the engine's
 * card choice continuation for its class.
 */
public sealed interface CardChoiceContext {

    /**
     * The chosen card in hand perpetually changes in every way of {@code changes}. When the choice is declined,
     * {@code ifDeclined} resolves instead, or nothing when it is {@code null}.
     */
    record ChangePerpetually(List<PerpetualCardChange> changes, CardEffect ifDeclined) implements CardChoiceContext {

        public ChangePerpetually {
            changes = List.copyOf(changes);
        }

        public ChangePerpetually(PerpetualCardChange... changes) {
            this(List.of(changes), null);
        }
    }

    /** The chosen card in hand goes outside the game and {@code outsideCard} comes from there into the hand. */
    record ExchangeWithOutsideGameCard(Card outsideCard) implements CardChoiceContext {
    }

    /**
     * {@code guessingPlayerId} guesses whether the chosen card's mana value is greater than {@code threshold}, for
     * {@code sourceCard}'s ability; {@code ifNoSpellCast} resolves when the guess leads to no spell being cast.
     */
    record GuessManaValue(UUID guessingPlayerId, Card sourceCard, int threshold, CardEffect ifNoSpellCast)
            implements CardChoiceContext {
    }

    /**
     * Each player secretly chooses a card in their hand and then all are revealed: those chosen so far, by the player
     * who chose them, and the players still to choose, in order.
     */
    record ChooseSecretlyThenReveal(List<UUID> remainingPlayerIds, Map<UUID, UUID> chosenCardIds, String sourceName)
            implements CardChoiceContext {

        public ChooseSecretlyThenReveal {
            remainingPlayerIds = List.copyOf(remainingPlayerIds);
            chosenCardIds = Collections.unmodifiableMap(new LinkedHashMap<>(chosenCardIds));
        }
    }

    /** {@code playerId}, whom the deciding player controls, plays the card chosen from their hand if able. */
    record ControlledPlayerPlays(UUID playerId) implements CardChoiceContext {
    }

    /** The chosen card in hand pays the cost of a planar ability whose mana is paid. */
    record PlanarAbilityCost(UUID sourceId, int abilityIndex, int xValue, UUID targetId, Zone targetZone)
            implements CardChoiceContext {
    }
}
