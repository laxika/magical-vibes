package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;

import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Function;

/**
 * How the AI activates an ability with exactly X targets ("Remove X ki counters from this creature: Tap X target
 * creatures"). It chooses its target before it is asked for X, so the X it then announces is the number of targets it
 * chose; any other X would make the activation illegal.
 */
public final class ExactXTargets {

    private ExactXTargets() {
    }

    /**
     * Whether the AI can activate {@code ability} of {@code source} with a target: true of every ability without
     * exactly X targets, and of one with them when it is asked for X as a number of counters to remove from
     * {@code source} and there is at least one. The AI announces no X above the least the ability allows, so any other
     * such ability would be activated with X 0, for which a target is illegal.
     */
    public static boolean canAnnounceTarget(Permanent source, ActivatedAbility ability) {
        return !ability.isExactXTargets() || ability.getEffects().stream()
                .filter(RemoveXCountersFromSourceCost.class::isInstance)
                .map(RemoveXCountersFromSourceCost.class::cast)
                .anyMatch(cost -> !cost.all() && !cost.fromGrantingEquipment()
                        && source.getCounterCount(cost.counterType()) > 0);
    }

    /**
     * The X that {@link GameData#pendingActivation}, waiting on {@code playerId}'s X, needs for the targets it already
     * names; empty when no such activation waits or its ability doesn't have exactly X targets.
     *
     * @param abilitiesOf the activated abilities of a permanent, in the engine's index order
     */
    public static OptionalInt requiredX(GameData gameData, UUID playerId,
                                        Function<Permanent, List<ActivatedAbility>> abilitiesOf) {
        PendingActivation pending = gameData.pendingActivation;
        if (pending == null || pending.costKey() == null || !pending.playerId().equals(playerId)
                || !(pending.request().source() instanceof ActivationSource.OnBattlefield onBattlefield)) {
            return OptionalInt.empty();
        }
        ActivationRequest request = pending.request();
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(onBattlefield.permanentId()))
                .map(abilitiesOf)
                .filter(abilities -> request.abilityIndex() < abilities.size()
                        && abilities.get(request.abilityIndex()).isExactXTargets())
                .mapToInt(abilities -> !request.targetIds().isEmpty() ? request.targetIds().size()
                        : request.targetId() != null ? 1 : 0)
                .findFirst();
    }
}
