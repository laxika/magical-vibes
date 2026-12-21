package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * The affected player picks which of several overlapping "prevent damage to a creature and gain that much life"
 * shields applies; the answer is the id of the player who gains the life.
 */
@Component
@RequiredArgsConstructor
public class CreaturePreventionLifeGainContinuation
        implements ListChoiceContinuation<ChoiceContext.CreaturePreventionLifeGainChoice> {

    private final LifeSupport lifeSupport;

    @Override
    public Set<Class<? extends ChoiceContext.CreaturePreventionLifeGainChoice>> contextTypes() {
        return Set.of(ChoiceContext.CreaturePreventionLifeGainChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.CreaturePreventionLifeGainChoice choice,
                          ListAnswer answer) {
        lifeSupport.applyGainLife(gameData, UUID.fromString(answer.key()), choice.preventedDamage(),
                "prevented damage");
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
