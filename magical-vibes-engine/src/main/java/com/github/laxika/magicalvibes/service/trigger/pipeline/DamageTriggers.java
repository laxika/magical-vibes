package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;
import com.github.laxika.magicalvibes.model.trigger.TriggerMultiplicity;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Triggers what damage dealt outside combat triggers, through {@link DamageDealtTriggers}, and the abilities that see
 * damage to you prevented ({@code DamagePreventedTrigger}, CR 615.1).
 */
@Service
public class DamageTriggers {

    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final GameLogService gameLogService;
    private final EventAbilitySupport eventAbilitySupport;
    private final DamageDealtTriggers damageDealtTriggers;

    public DamageTriggers(@Lazy TriggeredAbilityStackService triggeredAbilityStackService,
                          @Lazy ConditionEvaluationService conditionEvaluationService,
                          @Lazy GameLogService gameLogService, @Lazy EventAbilitySupport eventAbilitySupport,
                          @Lazy DamageDealtTriggers damageDealtTriggers) {
        this.triggeredAbilityStackService = triggeredAbilityStackService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.gameLogService = gameLogService;
        this.eventAbilitySupport = eventAbilitySupport;
        this.damageDealtTriggers = damageDealtTriggers;
    }

    /** Triggers the abilities {@code event} triggers (CR 603.2), each handed whole to the stack door. */
    public void trigger(GameData gameData, DamageDealtEvent event) {
        switch (event) {
            case DamageDealtEvent.DealtTogether dealt -> damageDealtTriggers.trigger(gameData, dealt);
            case DamageDealtEvent.PreventedToPlayer prevented ->
                    checkControllerDamagePreventedTriggers(gameData, prevented.playerId(), prevented.amount());
        }
    }

    /** "Whenever damage that would be dealt to you is prevented": the damage prevented is "that much". */
    private void checkControllerDamagePreventedTriggers(GameData gameData, UUID damagedPlayerId, int amount) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(damagedPlayerId);
        if (amount <= 0 || battlefield == null) {
            return;
        }
        for (Permanent permanent : List.copyOf(battlefield)) {
            for (TriggeredAbility ability : eventAbilitySupport.abilities(gameData, permanent,
                    Triggers.damageToYouPrevented())) {
                if (ability.options().multiplicity() != TriggerMultiplicity.EACH) {
                    throw new IllegalStateException("The collector of prevented damage reads no "
                            + ability.options().multiplicity() + ": " + ability);
                }
                ConditionContext context = ConditionContext.forPermanent(permanent, damagedPlayerId)
                        .withEventValue(amount);
                if (conditionEvaluationService.eventConditionMet(gameData, ability, context)
                        && triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        permanent.getCard(), permanent, damagedPlayerId, permanent.getCard().getName() + "'s ability",
                        context, entry -> entry.setEventValue(amount)))) {
                    gameLogService.append(gameData, GameLog.abilityTriggers(permanent.getCard()));
                }
            }
        }
    }
}
