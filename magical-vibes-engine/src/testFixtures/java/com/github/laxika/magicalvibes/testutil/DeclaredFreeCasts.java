package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.GameService;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * Lets a test name the spells a player casts from among several cards without paying their mana costs, in order, as a
 * shorthand for answering the round that asks for each ({@link CastCardsWithoutPayingManaCostEffect}). Whatever a cast
 * itself asks (targets, modes) is still the test's to answer. After the last of them the player casts no other.
 */
final class DeclaredFreeCasts {

    private final GameData gameData;
    private final GameService gameService;
    private final Deque<UUID> toCast = new ArrayDeque<>();
    private Player caster;
    private boolean begun;

    DeclaredFreeCasts(GameData gameData, GameService gameService) {
        this.gameData = gameData;
        this.gameService = gameService;
    }

    void declare(Player player, List<UUID> cardIds) {
        caster = player;
        begun = false;
        toCast.clear();
        toCast.addAll(cardIds);
        if (openRound() == null) {
            throw new IllegalStateException("No round of spells to cast is open: "
                    + gameData.interaction.activeInteraction());
        }
    }

    /**
     * Answers the open round of the declared casts, if one is open.
     *
     * @return whether it was answered
     */
    boolean answerOpenPrompt() {
        CastCardsWithoutPayingManaCostEffect round = caster == null ? null : openRound();
        if (round == null) {
            return false;
        }
        if (begun && round.chosenCardIds().isEmpty()) {
            // Another effect's first round: the declared casts ended without a round left to decline.
            caster = null;
            return false;
        }
        begun = true;
        Player player = caster;
        UUID next = toCast.pollFirst();
        if (next == null) {
            caster = null;
        }
        gameService.handleInteractionAnswer(gameData, player,
                new InteractionAnswer.CardsChosen(next == null ? List.of() : List.of(next)));
        return true;
    }

    private CastCardsWithoutPayingManaCostEffect openRound() {
        return gameData.interaction.activeInteraction() instanceof PendingInteraction.CardPick pick
                && pick.playerId().equals(caster.getId())
                && pick.context() instanceof CardChoiceContext.ForEffect(CastCardsWithoutPayingManaCostEffect round)
                ? round : null;
    }
}
