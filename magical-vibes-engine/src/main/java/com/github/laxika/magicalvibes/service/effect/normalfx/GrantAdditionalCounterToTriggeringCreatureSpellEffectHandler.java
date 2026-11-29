package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalCounterToTriggeringCreatureSpellEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Grants the triggering creature spell's permanent additional entry counters by recording them on that spell's
 * {@link StackEntry}, which {@code BattlefieldPlacementService} reads as the permanent enters. A spell that has
 * already left the stack gets nothing. The amount is evaluated now against the trigger's source (its last known
 * state once it has left the battlefield), or recorded to be counted as the permanent enters.
 */
@Component
@RequiredArgsConstructor
public class GrantAdditionalCounterToTriggeringCreatureSpellEffectHandler
        implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantAdditionalCounterToTriggeringCreatureSpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        GrantAdditionalCounterToTriggeringCreatureSpellEffect grant =
                (GrantAdditionalCounterToTriggeringCreatureSpellEffect) effect;
        StackEntry spellEntry = gameQueryService.findStackEntryByCardId(gameData, entry.getTriggeringCardId());
        if (spellEntry == null) {
            return;
        }

        if (grant.countedOnEntry()) {
            spellEntry.getGrantedEntryCounterAmounts().add(new StackEntry.EntryCounterAmount(
                    grant.counterType(), grant.amount(), entry.getControllerId()));
            return;
        }

        Permanent source = entry.getSourcePermanentId() == null
                ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int count = amountEvaluationService.evaluate(gameData, grant.amount(),
                AmountContext.forStackEntry(entry, source));
        if (count <= 0) {
            return;
        }

        spellEntry.grantEntryCounters(grant.counterType(), count);
        gameLogService.append(gameData, GameLog.cardThen(spellEntry.getCard(),
                " enters with " + count + " additional " + grant.counterType() + " counter(s)."));
    }
}
