package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageToTargetCreatureDamagedPlayerControlsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DealDamageToTargetCreatureDamagedPlayerControlsEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DealDamageToTargetCreatureDamagedPlayerControlsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DealDamageToTargetCreatureDamagedPlayerControlsEffect) effect;

        UUID defenderId = entry.getTargetId();
        if (defenderId == null) {
            return;
        }

        UUID creatureControllerId = defenderId;
        UUID chooserId = entry.getControllerId();
        if (e.targetPlayerChooses()) {
            if (!gameData.playerIds.contains(creatureControllerId)) {
                Permanent targetPermanent = gameQueryService.findPermanentById(gameData, creatureControllerId);
                if (targetPermanent == null) {
                    return;
                }
                creatureControllerId = gameQueryService.findPermanentController(gameData, targetPermanent.getId());
            }
            chooserId = creatureControllerId;
        }

        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(creatureControllerId);
        List<UUID> validIds = defenderBattlefield == null
                ? List.of()
                : defenderBattlefield.stream()
                        .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                        .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                        .map(Permanent::getId)
                        .toList();

        if (validIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard()).text(
                    "'s ability resolves, but " + gameData.playerIdToName.get(creatureControllerId)
                            + " has no valid creature targets.").build());
            return;
        }

        Permanent source = entry.getSourcePermanentId() == null
                ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                AmountContext.forStackEntry(entry, source));

        playerInputService.beginMultiPermanentChoice(gameData, chooserId, validIds, 1,
                new MultiPermanentChoiceContext.DealDamageToDamagedPlayerControls(entry, damage),
                entry.getCard().getName() + "'s ability — Choose target creature "
                        + gameData.playerIdToName.get(creatureControllerId) + " controls.");
    }
}
