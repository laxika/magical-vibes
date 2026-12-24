package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.List;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnCombatOpponentAtEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves the "At end of combat" trigger carrying {@link PutCounterOnCombatOpponentAtEndOfCombatEffect}:
 * puts the configured counters on each creature still blocking or blocked by the source. Greater
 * Werewolf-style "put a -0/-2 counter on each creature blocking or blocked by this creature."
 */
@Component
@RequiredArgsConstructor
public class PutCounterOnCombatOpponentAtEndOfCombatEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCounters {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final TapUntapSupport tapUntapSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCounterOnCombatOpponentAtEndOfCombatEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutCounterOnCombatOpponentAtEndOfCombatEffect counterEffect =
                (PutCounterOnCombatOpponentAtEndOfCombatEffect) effect;

        if (counterEffect.amount() <= 0) {
            return;
        }
        simultaneousCounterSupport.putThenGoOn(gameData, entry, combatOpponents(gameData, entry).stream()
                .map(opponent -> new ChoiceContext.PlannedCounters(opponent.getId(), counterEffect.counterType(),
                        counterEffect.amount(), entry.getControllerId()))
                .toList(), effect);
    }

    /**
     * The creatures still blocking or blocked by the source: one removed from combat since the block (e.g. by
     * regeneration) isn't, so it doesn't receive the counters.
     */
    private List<Permanent> combatOpponents(GameData gameData, StackEntry entry) {
        return CombatHistory.opponents(gameData.turnHistory(), entry.getSourcePermanentId()).stream()
                .map(opponentId -> gameQueryService.findPermanentById(gameData, opponentId))
                .filter(opponent -> opponent != null && gameQueryService.isCreature(gameData, opponent)
                        && (opponent.isBlocking() || opponent.isAttacking()))
                .toList();
    }

    /** Taps the creatures, and keeps those with a paralyzation counter from untapping. */
    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        PutCounterOnCombatOpponentAtEndOfCombatEffect counterEffect =
                (PutCounterOnCombatOpponentAtEndOfCombatEffect) step.effect();
        for (Permanent combatOpponent : combatOpponents(gameData, entry)) {
            if (counterEffect.alsoTap()) {
                tapUntapSupport.tapPermanent(gameData, combatOpponent, entry.getControllerId());
            }
            if (counterEffect.counterType() == CounterType.PARALYZATION) {
                CombatService.grantParalyzationRemoveAbility(gameData, entry, combatOpponent);
                if (combatOpponent.getCounterCount(CounterType.PARALYZATION) > 0) {
                    gameData.addFloatingEffect(new FloatingContinuousEffect(
                            UUID.randomUUID(), entry.getCard().getName(), null,
                            entry.getControllerId(), DoesntUntapEffect.self(),
                            combatOpponent.getId(), null,
                            new PermanentHasCountersPredicate(CounterType.PARALYZATION,
                                    combatOpponent.getLastCounterRemovalVersions()
                                            .getOrDefault(CounterType.PARALYZATION, 0L)),
                            Duration.PERMANENT, 0));
                }
            }
        }
    }
}
