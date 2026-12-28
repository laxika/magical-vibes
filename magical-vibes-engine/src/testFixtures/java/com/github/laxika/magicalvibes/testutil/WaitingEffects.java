package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.RegenerationShield;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapDuringNextUntapStepsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Reads what waits in a game for a later step, turn or event (delayed step abilities, untap steps to skip, control of a
 * player's next turn or combat), and puts shields in force or ends them, without the spell or ability that would.
 */
public final class WaitingEffects {

    private WaitingEffects() {
    }

    /** The delayed abilities that trigger at {@code moment}, in the order they were created. */
    public static List<TemporaryGlobalTriggeredAbility> stepAbilities(GameData gd, StepTrigger.Moment moment) {
        return List.copyOf(gd.temporaryGlobalTriggeredAbilities).stream()
                .filter(delayed -> delayed.ability().conditions().stream().anyMatch(condition ->
                        condition.trigger() instanceof StepTrigger step && step.moment() == moment))
                .toList();
    }

    /** How many of its controller's next untap steps {@code permanentId} doesn't untap during; 0 for none. */
    public static int nextUntapStepsSkipped(GameData gd, UUID permanentId) {
        return gd.floatingEffectsOnPermanent(permanentId, DoesntUntapDuringNextUntapStepsEffect.class).stream()
                .mapToInt(effect -> ((DoesntUntapDuringNextUntapStepsEffect) effect.effect()).untapSteps())
                .max().orElse(0);
    }

    /** The control effects waiting for the controlled player's next turn, as controlled player to controller. */
    public static Map<UUID, UUID> turnControl(GameData gd) {
        return playerControl(gd, Duration.Start.AFFECTED_PLAYERS_NEXT_TURN);
    }

    /** The control effects waiting for the controlled player's next combat phase, as controlled player to controller. */
    public static Map<UUID, UUID> combatControl(GameData gd) {
        return playerControl(gd, Duration.Start.AFFECTED_CONTROLLERS_NEXT_COMBAT);
    }

    /** The controlled player of each waiting control effect that promises an extra turn after it. */
    public static List<UUID> turnControlExtraTurns(GameData gd) {
        return List.copyOf(gd.scheduledFloatingEffects).stream()
                .filter(effect -> effect.effect() instanceof ControlPlayerEffect control && control.extraTurnAfter())
                .map(FloatingContinuousEffect::affectedPlayerId)
                .toList();
    }

    private static Map<UUID, UUID> playerControl(GameData gd, Duration.Start start) {
        Map<UUID, UUID> waiting = new HashMap<>();
        for (FloatingContinuousEffect effect : List.copyOf(gd.scheduledFloatingEffects)) {
            if (effect.effect() instanceof ControlPlayerEffect control && effect.duration().start() == start) {
                waiting.put(effect.affectedPlayerId(), control.controllerPlayerId());
            }
        }
        return waiting;
    }

    /** {@code count} regeneration shields on {@code permanentId}, until end of turn. */
    public static void addRegenerationShields(GameData gd, UUID permanentId, int count) {
        for (int i = 0; i < count; i++) {
            gd.addEffectOnPermanent("", null, null, RegenerationShield.PLAIN, permanentId, Duration.UNTIL_END_OF_TURN);
        }
    }

    /** Ends the shields of {@code type} in force that {@code which} accepts. */
    public static <T extends CardEffect> void endShields(GameData gd, Class<T> type, Predicate<T> which) {
        for (FloatingContinuousEffect shield : gd.shieldEffects(type)) {
            if (which.test(type.cast(shield.effect()))) {
                gd.endFloatingEffect(shield);
            }
        }
    }
}
