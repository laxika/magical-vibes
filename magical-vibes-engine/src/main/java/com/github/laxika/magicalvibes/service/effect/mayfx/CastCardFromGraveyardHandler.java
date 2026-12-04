package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileResolutionCastSupport;
import com.github.laxika.magicalvibes.service.input.MayCastHandlerService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Answers a {@link CastCardEffect} offer: a cast from a graveyard through {@link MayCastHandlerService}, or an exiled
 * card's cast for its mana cost with an "if you don't" through {@link ExileResolutionCastSupport}.
 */
@Component
@RequiredArgsConstructor
public class CastCardFromGraveyardHandler implements MayEffectHandlerBean {

    private final MayCastHandlerService mayCastHandlerService;
    private final ExileResolutionCastSupport exileResolutionCastSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastCardEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        CastCardEffect castEffect = ability.effects().stream()
                .filter(CastCardEffect.class::isInstance)
                .map(CastCardEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (castEffect != null && castEffect.landsPlayable()) {
            mayCastHandlerService.handlePlayLandFromLibraryChoice(gameData, player, accepted, ability);
        } else if (castEffect != null && castEffect.ifNotCastEffect() != null) {
            exileResolutionCastSupport.handle(gameData, player, accepted, ability, castEffect);
        } else if (castEffect != null) {
            if (accepted) {
                markOncePerTurnOnAcceptance(gameData, ability);
            }
            mayCastHandlerService.handleCastCardFromGraveyardChoice(
                    gameData, player, accepted, ability, castEffect);
        }
    }

    /**
     * "Do this only once each turn" (Emet-Selch of the Third Seat, CR 603.2h): the ability's opportunity is used up
     * only when the player agrees to cast, so declining leaves it available for a later event. The resolving entry
     * carries its ability's limit key, as its collector put it on the stack.
     */
    private void markOncePerTurnOnAcceptance(GameData gameData, PendingMayAbility ability) {
        if (ability.sourcePermanentId() == null || gameData.pendingEffectResolutionEntry == null) {
            return;
        }
        TriggeredAbilityStackService.markActionTaken(gameData, ability.sourcePermanentId(),
                gameData.pendingEffectResolutionEntry.getOnceEachTurnActionKey());
    }
}
