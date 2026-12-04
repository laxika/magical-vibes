package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link FightEffect}. A fight goes through {@link FightSupport#fight} (CR 701.14a): both creatures must be on
 * the battlefield and creatures (CR 701.14b), each deals damage as itself, and both are recorded as having fought. The
 * not-a-fight form ("it deals damage equal to its power to target creature. That creature deals damage equal to its
 * power to it") lets a source that left deal its damage as it last existed (CR 608.2h) and take none.
 */
@Component
@RequiredArgsConstructor
public class FightEffectHandler implements NormalEffectHandlerBean {

    private final FightSupport fightSupport;
    private final DamageSupport damageSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return FightEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        FightEffect fight = (FightEffect) effect;
        Permanent opponent = subjectResolutionService.permanent(gameData, entry, effect, fight.opponent());
        if (opponent == null) {
            return;
        }
        Permanent fighter = subjectResolutionService.permanent(gameData, entry, effect, fight.fighter());
        if (fight.fights()) {
            if (fighter == null || !gameQueryService.isCreature(gameData, fighter)
                    || !gameQueryService.isCreature(gameData, opponent)) {
                return;
            }
            gameLogService.append(gameData, GameLog.cardTextCard(fighter.getCard(), " fights ", opponent.getCard(), "."));
            fightSupport.fight(gameData, entry, fighter, opponent);
            gameOutcomeService.checkWinCondition(gameData);
            return;
        }
        dealPowerDamageToEachOther(gameData, entry, fight, fighter, opponent);
    }

    private void dealPowerDamageToEachOther(GameData gameData, StackEntry entry, FightEffect fight,
                                            Permanent fighter, Permanent opponent) {
        Permanent fighterForPower = fighter != null ? fighter
                : fight.fighter() instanceof PermanentSubject.Source ? entry.getSourcePermanentSnapshot() : null;
        if (fighterForPower == null
                || (fighter != null && !gameQueryService.isCreature(gameData, fighter))
                || !gameQueryService.isCreature(gameData, opponent)) {
            return;
        }
        int fighterPower = gameQueryService.getPowerBasedDamage(gameData, fighterForPower);
        int opponentPower = gameQueryService.getPowerBasedDamage(gameData, opponent);
        damageSupport.dealCreatureDamage(gameData, entry, opponent, fighterPower);
        if (fighter != null) {
            damageSupport.dealCreatureDamage(gameData, entry, fighter, opponentPower, opponent);
        }
        gameOutcomeService.checkWinCondition(gameData);
    }
}
