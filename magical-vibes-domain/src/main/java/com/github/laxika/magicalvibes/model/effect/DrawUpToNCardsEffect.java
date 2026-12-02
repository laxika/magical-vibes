package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * "[Player] may draw up to {@code max} cards": the drawing player chooses a number from 0 to {@code max} as it resolves
 * and draws that many. Its own verb beside {@link DrawCardEffect}: the number is the drawer's choice to draw, which an
 * effect that lets a player draw no more than one card each turn restricts (CR 121.2b). Used by Trade Secrets
 * ({@code you()}), Fatal Lore's "that player draws up to three cards" ({@link Subjects#modeChooser()}) and Arcane
 * Denial's delayed upkeep draw ({@link Subjects#targetPlayerDeclaredElsewhere()}, the spell's controller it recorded).
 *
 * @param max    the largest number of cards that may be drawn
 * @param player who chooses the number and draws; it names one player and declares no target
 */
public record DrawUpToNCardsEffect(int max, PlayerSubject player) implements CardDrawingEffect {

    public DrawUpToNCardsEffect {
        Objects.requireNonNull(player, "player");
    }

    /** "You may draw up to {@code max} cards." */
    public DrawUpToNCardsEffect(int max) {
        this(max, Subjects.you());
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
