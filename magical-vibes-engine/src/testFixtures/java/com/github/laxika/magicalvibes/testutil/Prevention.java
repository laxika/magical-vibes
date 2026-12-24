package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import java.util.List;
import com.github.laxika.magicalvibes.model.effect.DamageLifeFloorEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.PlayerSourceDamagePrevention;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Puts floating damage-prevention effects (CR 615) in force for a test, and reads back whom they apply to, as the
 * sets the effects used to be kept in.
 */
public final class Prevention {

    private Prevention() {
    }

    /** Puts {@code effect} in force on every player and permanent until end of turn. */
    public static void add(GameData gd, PreventDamageEffect effect) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, null, effect, null,
                Duration.UNTIL_END_OF_TURN));
    }

    /** Puts {@code effect} in force on {@code playerId} (its controller) until end of turn. */
    public static void addOnPlayer(GameData gd, PreventDamageEffect effect, UUID playerId) {
        addOnPlayer(gd, effect, playerId, Duration.UNTIL_END_OF_TURN);
    }

    /** Puts {@code effect} in force on {@code playerId} (its controller) for {@code duration}. */
    public static void addOnPlayer(GameData gd, PreventDamageEffect effect, UUID playerId, Duration duration) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, playerId, effect, playerId, duration));
    }

    /** Puts {@code effect} in force until end of turn, its target the permanent {@code permanentId}. */
    public static void addOnPermanent(GameData gd, PreventDamageEffect effect, UUID permanentId) {
        DamageMatch damage = effect.damage();
        DamageMatch named = damage.dealers() != null
                ? damage.withDealersNamed(new PermanentIsSpecificPermanentPredicate(permanentId))
                : damage.withRecipients(Subjects.named(permanentId), null);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, null, effect.inForceAs(named),
                permanentId, Duration.UNTIL_END_OF_TURN));
    }

    private static Stream<PreventDamageEffect> allDamage(GameData gd, DamageMatch.DamageKind kind) {
        return gd.shields(PreventDamageEffect.class).stream()
                .filter(prevention -> prevention.amount() instanceof PreventedAmount.All
                        && prevention.damage().damage() == kind);
    }

    /** Whether a "prevent all combat damage that would be dealt this turn" is in force. */
    public static boolean allCombatDamagePrevented(GameData gd) {
        DamageMatch allCombat = PreventDamageEffect.allCombat().damage();
        return allDamage(gd, DamageMatch.DamageKind.COMBAT).anyMatch(prevention -> prevention.damage().equals(allCombat));
    }

    private static Set<UUID> dealers(GameData gd, DamageMatch.DamageKind kind) {
        Set<UUID> result = new HashSet<>();
        allDamage(gd, kind).forEach(prevention -> {
            if (prevention.damage().sources() instanceof PermanentIsSpecificPermanentPredicate(UUID permanentId)) {
                result.add(permanentId);
            }
        });
        return result;
    }

    private static Set<UUID> recipients(GameData gd, DamageMatch.DamageKind kind) {
        Set<UUID> result = new HashSet<>();
        allDamage(gd, kind).forEach(prevention -> {
            if (prevention.damage().permanents() instanceof PermanentSubject.Named(UUID permanentId)) {
                result.add(permanentId);
            }
        });
        return result;
    }

    /** The ids of the sources {@code playerId}'s "prevent all damage a source of your choice would deal to you" names. */
    public static Set<UUID> sourceIds(GameData gd, UUID playerId) {
        Set<UUID> result = new HashSet<>();
        gd.floatingPlayerEffects(playerId, PlayerSourceDamagePrevention.class)
                .forEach(prevention -> result.addAll(((PlayerSourceDamagePrevention) prevention).sourceIds()));
        return result;
    }

    /** The players that have a chosen-source prevention in force. */
    public static Set<UUID> playersWithSourcePrevention(GameData gd) {
        return gd.playersWithFloatingEffect(PlayerSourceDamagePrevention.class);
    }

    /** The players the floating effects of {@code type} name, once for each effect, oldest first. */
    public static List<UUID> playersOf(GameData gd, Class<? extends CardEffect> type) {
        return gd.floatingEffectsOfTypes(type).stream().map(FloatingContinuousEffect::affectedPlayerId).toList();
    }

    /** The highest "damage can't reduce your life total below" floor floating on {@code playerId}, or 0. */
    public static int damageLifeFloor(GameData gd, UUID playerId) {
        return gd.floatingPlayerEffects(playerId, DamageLifeFloorEffect.class).stream()
                .mapToInt(effect -> ((DamageLifeFloorEffect) effect).floor()).max().orElse(0);
    }

    /** The colors of every floating "prevent all damage from [colors] sources" effect. */
    public static Set<CardColor> sourceColors(GameData gd) {
        Set<CardColor> result = new HashSet<>();
        allDamage(gd, DamageMatch.DamageKind.ALL).forEach(prevention -> {
            if (prevention.damage().sources() instanceof PermanentColorInPredicate(Set<CardColor> colors)) {
                result.addAll(colors);
            }
        });
        return result;
    }

    /** The players all damage to which is prevented, whoever deals it. */
    public static Set<UUID> playersWithAllDamagePrevented(GameData gd) {
        Set<UUID> result = new HashSet<>();
        for (FloatingContinuousEffect floating : gd.shieldEffects(PreventDamageEffect.class)) {
            PreventDamageEffect prevention = (PreventDamageEffect) floating.effect();
            if (prevention.amount() instanceof PreventedAmount.All && prevention.damage().coversAnySource()
                    && prevention.damage().damage() == DamageMatch.DamageKind.ALL
                    && prevention.damage().players() instanceof PlayerSubject.You) {
                result.add(floating.controllerId());
            }
        }
        return result;
    }

    /** Permanents prevented from dealing damage this turn. */
    public static Set<UUID> preventedFromDealing(GameData gd) {
        return dealers(gd, DamageMatch.DamageKind.ALL);
    }

    /** Permanents prevented from dealing combat damage. */
    public static Set<UUID> preventedFromDealingCombat(GameData gd) {
        return dealers(gd, DamageMatch.DamageKind.COMBAT);
    }

    /** Permanents all damage to which is prevented this turn. */
    public static Set<UUID> allDamagePrevented(GameData gd) {
        return recipients(gd, DamageMatch.DamageKind.ALL);
    }

    /** Permanents all combat damage to which is prevented. */
    public static Set<UUID> combatDamagePrevented(GameData gd) {
        return recipients(gd, DamageMatch.DamageKind.COMBAT);
    }
}
