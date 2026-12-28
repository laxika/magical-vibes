package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileAnyManaTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCastWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Reads the permissions to play exiled cards that a game holds: who has them, how long they last, and their terms. */
public final class ExilePlayPermissions {

    private ExilePlayPermissions() {
    }

    /** The player who holds the permission that applies now to the exiled card {@code cardId}, or {@code null}. */
    public static UUID holder(GameData gd, UUID cardId) {
        return gd.exilePlayPermission(cardId).map(ExilePlayPermissionEffect::holderId).orElse(null);
    }

    /** The cards that have a permission now, each with the player who holds it. */
    public static Map<UUID, UUID> holders(GameData gd) {
        Map<UUID, UUID> holders = new HashMap<>();
        for (FloatingContinuousEffect effect : gd.floatingEffectsOfTypes(ExilePlayPermissionEffect.class)) {
            holders.put(effect.affectedCardId(), ((ExilePlayPermissionEffect) effect.effect()).holderId());
        }
        return holders;
    }

    /** The duration of the permission on {@code cardId}, begun or waiting to begin, or {@code null} without one. */
    public static Duration duration(GameData gd, UUID cardId) {
        return begunOrWaiting(gd).filter(effect -> cardId.equals(effect.affectedCardId()))
                .map(FloatingContinuousEffect::duration).findFirst().orElse(null);
    }

    /** The cards whose permission has {@code duration}, begun or waiting to begin. */
    public static Set<UUID> cardsWithDuration(GameData gd, Duration duration) {
        return durationPlayers(gd, duration).keySet();
    }

    /**
     * The cards whose permission has {@code duration}, begun or waiting to begin, each with the player the duration's
     * "your" names.
     */
    public static Map<UUID, UUID> durationPlayers(GameData gd, Duration duration) {
        Map<UUID, UUID> players = new HashMap<>();
        begunOrWaiting(gd).filter(effect -> duration.equals(effect.duration()))
                .forEach(effect -> players.put(effect.affectedCardId(), effect.controllerId()));
        return players;
    }

    /** The cards that may be played without paying their mana cost, by their permission or on their own. */
    public static Set<UUID> withoutPayingCardIds(GameData gd) {
        return with(cardIds(gd, ExilePlayPermissionEffect::withoutPayingManaCost),
                gd.floatingEffectsOfTypes(ExileCastWithoutPayingManaCostEffect.class));
    }

    /** The cards that may be cast spending mana of any type, by their permission or on their own. */
    public static Set<UUID> anyManaTypeCardIds(GameData gd) {
        return with(cardIds(gd, ExilePlayPermissionEffect::anyManaType),
                gd.floatingEffectsOfTypes(ExileAnyManaTypeEffect.class));
    }

    /** The cards whose permission lets them be cast by paying life equal to their mana value. */
    public static Set<UUID> forLifeCardIds(GameData gd) {
        return cardIds(gd, ExilePlayPermissionEffect::forLifeEqualToManaValue);
    }

    private static Set<UUID> cardIds(GameData gd, Predicate<ExilePlayPermissionEffect> matches) {
        Set<UUID> cardIds = new HashSet<>();
        for (FloatingContinuousEffect effect : gd.floatingEffectsOfTypes(ExilePlayPermissionEffect.class)) {
            if (matches.test((ExilePlayPermissionEffect) effect.effect())) {
                cardIds.add(effect.affectedCardId());
            }
        }
        return cardIds;
    }

    private static Set<UUID> with(Set<UUID> cardIds, List<FloatingContinuousEffect> onTheirOwn) {
        onTheirOwn.forEach(effect -> cardIds.add(effect.affectedCardId()));
        return cardIds;
    }

    private static Stream<FloatingContinuousEffect> begunOrWaiting(GameData gd) {
        List<FloatingContinuousEffect> all = new ArrayList<>(gd.floatingEffects);
        all.addAll(gd.scheduledFloatingEffects);
        return all.stream().filter(effect -> effect.effect() instanceof ExilePlayPermissionEffect);
    }
}
