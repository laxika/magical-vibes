package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;

import java.util.Objects;

/**
 * The player {@code player} names matches {@code filter}, judged as the condition is checked with the condition's
 * controller as the comparing player: "draw a card if that player has more cards in hand than each other player" is
 * {@code new PlayerMatches(Subjects.triggeringPlayer(), PlayerHasMostCardsInHandPredicate.strictly())}. Not met when
 * the subject names no player; when it names several, each must match. A subject that reads a stack entry is judged
 * only where the condition has one (an effect's "if" as it resolves).
 */
public record PlayerMatches(PlayerSubject player, PlayerPredicate filter) implements CombinedCondition {

    public PlayerMatches {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(filter, "filter");
        if (player.declaresTarget()) {
            throw new IllegalArgumentException("A target player's condition is TargetPlayerMatches: " + player);
        }
    }

    @Override
    public String conditionName() {
        return "that player matches " + filter;
    }

    @Override
    public String conditionNotMetReason() {
        return "that player does not match " + filter;
    }
}
