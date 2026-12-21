package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.DrainTargetPlayersLandManaEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The drained player picks which mana ability of their land a resolving land drain activates (Drain Power); the
 * answer's position among the options is the ability's position among {@code abilityIndices}.
 */
@Component
@RequiredArgsConstructor
public class LandManaDrainContinuation implements ListChoiceContinuation<ChoiceContext.LandManaDrainAbilityChoice> {

    private final DrainTargetPlayersLandManaEffectHandler landManaDrainHandler;

    @Override
    public Set<Class<? extends ChoiceContext.LandManaDrainAbilityChoice>> contextTypes() {
        return Set.of(ChoiceContext.LandManaDrainAbilityChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.LandManaDrainAbilityChoice choice,
                          ListAnswer answer) {
        landManaDrainHandler.activateLandAbility(gameData, choice.entry(), choice.playerId(), choice.landId(),
                choice.abilityIndices().get(answer.index()), choice.remainingLandIds(), choice.delayedColorless());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
