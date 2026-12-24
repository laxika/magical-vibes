package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerIdPredicate;
import java.util.HashMap;
import java.util.List;
import com.github.laxika.magicalvibes.model.effect.DamageLifeFloorEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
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
                ? damage.withDealerNamed(permanentId)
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
            if (prevention.damage().sourceId() != null && prevention.damage().permanents() != null
                    && prevention.damage().players() != null) {
                result.add(prevention.damage().sourceId());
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
        chosenSourcePreventions(gd).filter(floating -> playerId.equals(floating.controllerId()))
                .forEach(floating -> result.add(((PreventDamageEffect) floating.effect()).damage().sourceId()));
        return result;
    }

    /** The players that have a chosen-source prevention in force. */
    public static Set<UUID> playersWithSourcePrevention(GameData gd) {
        return chosenSourcePreventions(gd).map(FloatingContinuousEffect::controllerId).collect(Collectors.toSet());
    }

    private static Stream<FloatingContinuousEffect> chosenSourcePreventions(GameData gd) {
        return gd.shieldEffects(PreventDamageEffect.class).stream().filter(floating -> {
            PreventDamageEffect prevention = (PreventDamageEffect) floating.effect();
            return prevention.amount() instanceof PreventedAmount.All && prevention.damage().sourceId() != null
                    && prevention.damage().players() != null && prevention.damage().permanents() == null;
        });
    }

    /** Puts "prevent the next {@code amount} damage that would be dealt to {@code recipientId}" in force this turn. */
    public static FloatingContinuousEffect preventNext(GameData gd, UUID recipientId, int amount) {
        return addNext(gd, recipientId, PreventDamageEffect.nextToTarget(amount));
    }

    /** Temper's prevention of the next {@code amount} damage to {@code permanentId}, which puts +1/+1 counters on it. */
    public static void preventNextPuttingCounters(GameData gd, UUID permanentId, int amount) {
        addNext(gd, permanentId, PreventDamageEffect.nextToTarget(amount).andThen(PreventionRider.forEachRecipient(
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ONE_PLUS_ONE, new EventValue()))
                .inForceAs(new Card(), null)));
    }

    private static FloatingContinuousEffect addNext(GameData gd, UUID recipientId, PreventDamageEffect next) {
        DamageMatch damage = gd.playerIds.contains(recipientId)
                ? next.damage().withRecipients(null, Subjects.player(recipientId))
                : next.damage().withRecipients(Subjects.named(recipientId), null);
        return gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, recipientId, next.inForceAs(damage),
                null, Duration.UNTIL_END_OF_TURN));
    }

    /** How much of the next damage to {@code recipientId}, a permanent or player, from any source is still prevented. */
    public static int next(GameData gd, UUID recipientId) {
        return nextShields(gd).filter(next -> recipientId.equals(recipient(next.damage())))
                .mapToInt(PreventDamageEffect::left).sum();
    }

    /** Uses up {@code amount} of the oldest "prevent the next N damage" shield of {@code recipientId}. */
    public static void useNext(GameData gd, UUID recipientId, int amount) {
        FloatingContinuousEffect shield = gd.shieldEffects(PreventDamageEffect.class).stream()
                .filter(floating -> ((PreventDamageEffect) floating.effect()).amount() instanceof PreventedAmount.Next
                        && recipientId.equals(recipient(((PreventDamageEffect) floating.effect()).damage())))
                .findFirst().orElseThrow();
        PreventDamageEffect next = (PreventDamageEffect) shield.effect();
        if (amount >= next.left()) {
            gd.endFloatingEffect(shield);
        } else {
            gd.reduceShield(shield, next.reducedBy(amount));
        }
    }

    /** What is left of each "prevent the next N damage" shield in force, oldest first. */
    public static List<Integer> nextShieldsLeft(GameData gd) {
        return nextShields(gd).map(PreventDamageEffect::left).toList();
    }

    /** How much of the next damage to each player with such a shield is still prevented. */
    public static Map<UUID, Integer> nextToPlayers(GameData gd) {
        Map<UUID, Integer> result = new HashMap<>();
        nextShields(gd).filter(next -> next.damage().players() != null)
                .forEach(next -> result.merge(recipient(next.damage()), next.left(), Integer::sum));
        return result;
    }

    private static Stream<PreventDamageEffect> nextShields(GameData gd) {
        return gd.shields(PreventDamageEffect.class).stream()
                .filter(prevention -> prevention.amount() instanceof PreventedAmount.Next);
    }

    private static UUID recipient(DamageMatch damage) {
        if (damage.permanents() instanceof PermanentSubject.Named(UUID permanentId)) {
            return permanentId;
        }
        return damage.players() instanceof PlayerSubject.Matching(PlayerSubject ignored, PlayerIdPredicate(UUID playerId))
                ? playerId : null;
    }

    /**
     * A "the next time that source would deal damage" prevention in force.
     *
     * @param sourceId the source
     * @param playerId its controller
     * @param gainLife whether its controller gains life for the damage it prevents
     */
    public record NextTime(UUID sourceId, UUID playerId, boolean gainLife) {
    }

    /** The "the next time that source would deal damage" preventions in force, oldest first. */
    public static List<NextTime> nextTime(GameData gd) {
        return gd.shieldEffects(PreventDamageEffect.class).stream()
                .filter(floating -> ((PreventDamageEffect) floating.effect()).amount() instanceof PreventedAmount.NextTime)
                .map(floating -> {
                    PreventDamageEffect prevention = (PreventDamageEffect) floating.effect();
                    return new NextTime(prevention.damage().sourceId(), floating.controllerId(),
                            prevention.rider() != null && prevention.rider().effects().stream()
                                    .anyMatch(GainLifeEffect.class::isInstance));
                }).toList();
    }

    /** Puts "the next time {@code sourceId} would deal damage this turn, prevent that damage" in force. */
    public static void preventNextTime(GameData gd, UUID sourceId) {
        addBySource(gd, PreventDamageEffect.toEveryone().onlyNextTime(), sourceId, null);
    }

    /** Puts {@code effect} in force for the damage of the object {@code sourceId}, {@code controllerId} its "you". */
    public static void addBySource(GameData gd, PreventDamageEffect effect, UUID sourceId, UUID controllerId) {
        if (effect.rider() != null) {
            effect = effect.andThen(effect.rider().inForceAs(new Card(), null));
        }
        gd.addShield("Test", null, controllerId, null, effect.inForceAs(effect.damage().withDealerNamed(sourceId)),
                Duration.UNTIL_END_OF_TURN);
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
