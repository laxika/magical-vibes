package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.OptionalPreventionRiderEffect;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.PreventionRiders;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Does what a prevention effect may do for the damage it prevented (Channel Harm) once its controller chose to. */
@Component
@RequiredArgsConstructor
public class OptionalPreventionRiderHandler implements MayEffectHandlerBean {

    private final PreventionRiders preventionRiders;
    private final InputCompletionService inputCompletionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return OptionalPreventionRiderEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        if (accepted) {
            preventionRiders.applyAccepted(gameData,
                    ((OptionalPreventionRiderEffect) ability.effects().getFirst()).pending());
        }
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }
}
