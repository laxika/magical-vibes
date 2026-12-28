package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.AssignNoCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.OnlyMatchingCreaturesCanAttackThisCombatEffect;
import com.github.laxika.magicalvibes.model.effect.SkipDrawStepEffect;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.effect.SkipNextEffect;
import com.github.laxika.magicalvibes.model.effect.SkipStepOrPhaseKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Puts the floating combat-structure effects (taunts, chosen attackers, skipped steps, "assigns no combat damage") in
 * force for a test, and reads back what is in force, as the fields they used to be kept in.
 */
public final class FloatingCombatRules {

    private FloatingCombatRules() {
    }

    /** The creatures {@code affectedPlayerId} controls must attack {@code attackTargetId} this turn if able. */
    public static void taunt(GameData gd, UUID controllerId, UUID affectedPlayerId, UUID attackTargetId) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, controllerId, tauntEffect(
                affectedPlayerId, attackTargetId), affectedPlayerId, Duration.UNTIL_END_OF_TURN));
    }

    /** The same, during {@code affectedPlayerId}'s next turn. */
    public static void tauntNextTurn(GameData gd, UUID controllerId, UUID affectedPlayerId, UUID attackTargetId) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, controllerId, tauntEffect(
                affectedPlayerId, attackTargetId), affectedPlayerId, Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN));
    }

    private static MustAttackEffect tauntEffect(UUID affectedPlayerId, UUID attackTargetId) {
        return new MustAttackEffect(Subjects.allCreatures(), new PermanentControlledByPlayerPredicate(affectedPlayerId),
                attackTargetId);
    }

    /** What the taunts in force on {@code affectedPlayerId} make its creatures attack. */
    public static List<UUID> tauntTargets(GameData gd, UUID affectedPlayerId) {
        return gd.floatingEffectsOnPlayer(affectedPlayerId, MustAttackEffect.class).stream()
                .map(effect -> ((MustAttackEffect) effect.effect()).requiredAttackTargetId())
                .toList();
    }

    /** What the taunts waiting for the affected player's next turn make its creatures attack. */
    public static List<UUID> scheduledTauntTargets(GameData gd, UUID affectedPlayerId) {
        return gd.scheduledFloatingEffects.stream()
                .filter(effect -> affectedPlayerId.equals(effect.affectedPlayerId())
                        && effect.effect() instanceof MustAttackEffect)
                .map(effect -> ((MustAttackEffect) effect.effect()).requiredAttackTargetId())
                .toList();
    }

    /** What the requirements waiting for the controller's next turn make {@code creatureId} attack. */
    public static List<UUID> scheduledRequiredTargets(GameData gd, UUID creatureId) {
        return gd.scheduledFloatingEffects.stream()
                .filter(effect -> creatureId.equals(effect.affectedPermanentId())
                        && effect.effect() instanceof MustAttackEffect)
                .map(effect -> ((MustAttackEffect) effect.effect()).requiredAttackTargetId())
                .toList();
    }

    /** Only {@code chosen} can attack this turn, and they attack if able. */
    public static void chosenAttackers(GameData gd, UUID controllerId, UUID playerId, Set<UUID> chosen) {
        OnlyMatchingCreaturesCanAttackThisCombatEffect onlyChosen = OnlyMatchingCreaturesCanAttackThisCombatEffect.only(chosen);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, controllerId,
                new MustAttackEffect(Subjects.allCreatures(), onlyChosen.filter()), playerId, Duration.UNTIL_END_OF_TURN));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, controllerId,
                onlyChosen, playerId, Duration.UNTIL_END_OF_TURN));
    }

    /** The sets of creatures the chosen-attackers effects in force allow to attack. */
    public static List<Set<UUID>> chosenAttackers(GameData gd, UUID playerId) {
        return gd.floatingEffectsOnPlayer(playerId, OnlyMatchingCreaturesCanAttackThisCombatEffect.class).stream()
                .map(effect -> chosenIds((OnlyMatchingCreaturesCanAttackThisCombatEffect) effect.effect()))
                .toList();
    }

    /** The sets of creatures the chosen-attackers effects waiting for the player's next turn allow to attack. */
    public static List<Set<UUID>> scheduledChosenAttackers(GameData gd, UUID playerId) {
        return gd.scheduledFloatingEffects.stream()
                .filter(effect -> playerId.equals(effect.affectedPlayerId())
                        && effect.effect() instanceof OnlyMatchingCreaturesCanAttackThisCombatEffect)
                .map(effect -> chosenIds((OnlyMatchingCreaturesCanAttackThisCombatEffect) effect.effect()))
                .toList();
    }

    private static Set<UUID> chosenIds(OnlyMatchingCreaturesCanAttackThisCombatEffect only) {
        return ((PermanentAnyOfPredicate) only.filter()).predicates().stream()
                .map(predicate -> ((PermanentIsSpecificPermanentPredicate) predicate).permanentId())
                .collect(Collectors.toSet());
    }

    /** {@code playerId} skips every {@code kind} step or phase this turn. */
    public static void skipThisTurn(GameData gd, UUID playerId, SkipStepOrPhaseKind kind) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, playerId,
                new SkipDrawStepEffect(kind), playerId, Duration.UNTIL_END_OF_TURN));
    }

    /** Whether a skip of every {@code kind} step or phase waits for {@code playerId}'s next turn. */
    public static boolean skipsNextTurn(GameData gd, UUID playerId, SkipStepOrPhaseKind kind) {
        return gd.scheduledFloatingEffects.stream().anyMatch(effect -> playerId.equals(effect.affectedPlayerId())
                && effect.effect() instanceof SkipDrawStepEffect skip && skip.kind() == kind);
    }

    /** {@code creatureId} assigns no combat damage for {@code duration}. */
    public static void assignNoCombatDamage(GameData gd, UUID creatureId, Duration duration) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, null,
                new AssignNoCombatDamageEffect(), creatureId, duration));
    }

    /** The queued skips of the next combat phase of {@code playerId}: the counted ones and the ones for this turn. */
    public static int queuedCombatPhaseSkips(GameData gd, UUID playerId) {
        return skipNextCount(gd, playerId, SkipKind.COMBAT_PHASE);
    }

    /** The waiting "skip your next …" effects of {@code kind} on {@code playerId}, on every player when it is null. */
    public static int skipNextCount(GameData gd, UUID playerId, SkipKind kind) {
        return (int) gd.floatingEffectsOfTypes(SkipNextEffect.class).stream()
                .filter(effect -> effect.effect() instanceof SkipNextEffect skip
                        && skip.kind() == kind && !skip.allCombatPhasesOfNextTurn())
                .filter(effect -> effect.affectedPlayerId() != null
                        && (playerId == null || playerId.equals(effect.affectedPlayerId())))
                .count();
    }

    /** What the newest requirement on {@code creatureId} that names a defender makes it attack, or {@code null}. */
    public static UUID mustAttackDefender(GameData gd, UUID creatureId) {
        return gd.floatingEffectsOnPermanent(creatureId, MustAttackEffect.class).stream()
                .map(effect -> ((MustAttackEffect) effect.effect()).requiredAttackTargetId())
                .filter(Objects::nonNull)
                .reduce((older, newer) -> newer).orElse(null);
    }

    /** {@code count} "skip your next …" effects of {@code kind} wait on {@code playerId}, one per resolution. */
    public static void skipNext(GameData gd, UUID playerId, SkipKind kind, int count) {
        for (int i = 0; i < count; i++) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, playerId,
                    new SkipNextEffect(kind), playerId, Duration.PERMANENT));
        }
    }
}
