package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityToCastSpellEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class GrantTriggeredAbilityToCastSpellEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final CastSpellGrantSupport castSpellGrantSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantTriggeredAbilityToCastSpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var grant = (GrantTriggeredAbilityToCastSpellEffect) effect;
        castSpellGrantSupport.spell(gameData, entry, grant.castThisWay()).ifPresent(spell -> {
            spell.addPersistentAbilityOnEntry(grant.grantedAbility());
            gameLogService.append(gameData, GameLog.cardThen(spell.getCard(),
                    " gains a triggered ability as it enters the battlefield."));
        });
    }
}
