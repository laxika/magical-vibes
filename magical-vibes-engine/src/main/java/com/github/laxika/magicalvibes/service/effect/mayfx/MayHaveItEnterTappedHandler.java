package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayHaveItEnterTappedEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The answer to "you may have this permanent enter tapped. If you do, [effect]" ({@link MayHaveItEnterTappedEffect}),
 * asked by {@link PreEntryChoiceSupport} before the permanent enters (CR 614.12a): accepting instructs the permanent
 * to enter tapped and resolves the "if you do" effect as part of its entry, inside whatever resolution put it onto the
 * battlefield; either answer resumes the paused entry.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayHaveItEnterTappedHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    private final ObjectProvider<EffectResolutionService> effectResolutionService;
    private final ObjectProvider<PreEntryChoiceSupport> preEntryChoiceSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayHaveItEnterTappedEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        MayHaveItEnterTappedEffect effect = ability.effects().stream()
                .filter(MayHaveItEnterTappedEffect.class::isInstance)
                .map(MayHaveItEnterTappedEffect.class::cast)
                .findFirst().orElseThrow();
        BattlefieldEntryRequest request = effect.entryRequest();
        if (request == null) {
            throw new IllegalStateException("The enter-tapped question has no paused entry");
        }
        Permanent entering = request.permanent();
        entering.answerEntryChoice(MayHaveItEnterTappedEffect.class);
        if (accepted) {
            entering.tap();
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " has ", ability.sourceCard(), " enter tapped."));
            log.info("Game {} - {} has {} enter tapped", gameData.id, player.getUsername(),
                    ability.sourceCard().getName());
            StackEntry ifYouDo = StackEntry.carrier(ability.sourceCard(), request.controllerId(),
                    ability.sourceCard().getName() + "'s ability", List.of(effect.ifYouDo()), null, entering.getId());
            ifYouDo.setNonTargeting(true);
            effectResolutionService.getObject().resolveNestedInCurrentResolution(gameData, ifYouDo);
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " has ", ability.sourceCard(), " enter untapped."));
        }
        preEntryChoiceSupport.getObject().resumeEntry(gameData, request);
    }
}
