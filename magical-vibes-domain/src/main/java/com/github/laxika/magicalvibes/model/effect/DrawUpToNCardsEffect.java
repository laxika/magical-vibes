package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * "[Player] may draw up to {@code max} cards": the drawing player chooses a number from 0 to {@code max} as it resolves
 * and draws that many. Its own verb beside {@link DrawCardEffect}: the number is the drawer's choice to draw, so a
 * player an effect stops from drawing that many can't choose it (CR 121.2b, 121.3).
 *
 * <p>Several players each choose in APNAP order before any of them draws (CR 608.2e): "each player may draw up to two
 * cards" is over {@code eachPlayer()} (Truce, Temporary Truce). What a player drew is
 * {@code AmountThisWay.cardsYouDrew()} for a later step evaluated for each of them. Where the rulings have each player
 * choose and draw before the next one chooses, it is a run for each: {@link #eachInTurn} (Diminishing Returns, Shah of
 * Naar Isle, Indentured Djinn).
 *
 * @param max    the largest number of cards a player may draw
 * @param player who chooses a number and draws; declares no target
 */
public record DrawUpToNCardsEffect(int max, PlayerSubject player) implements CardDrawingEffect {

    public DrawUpToNCardsEffect {
        Objects.requireNonNull(player, "player");
        if (player.declaresTarget()) {
            throw new IllegalArgumentException("Who may draw is no target of this step: " + player);
        }
    }

    /** "You may draw up to {@code max} cards." */
    public DrawUpToNCardsEffect(int max) {
        this(max, Subjects.you());
    }

    /**
     * "[Players] each draw up to {@code max} cards", one player after another choosing and drawing before the next one
     * chooses.
     */
    public static RepeatEffect eachInTurn(int max, PlayerSubject players) {
        return RepeatEffect.forEachPlayer(players, new DrawUpToNCardsEffect(max, Subjects.triggeringPlayer()));
    }

    @Override
    public DynamicAmount drawnCardAmount() {
        return new Fixed(max);
    }

    @Override
    public PlayerSubject drawingPlayer() {
        return player;
    }
}
