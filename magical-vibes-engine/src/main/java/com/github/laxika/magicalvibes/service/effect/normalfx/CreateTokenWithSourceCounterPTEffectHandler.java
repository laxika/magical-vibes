package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountersOnLinkedPermanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenWithSourceCounterPTEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CreateTokenWithSourceCounterPTEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCreation {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenWithSourceCounterPTEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var create = (CreateTokenWithSourceCounterPTEffect) effect;
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId == null) {
            return;
        }

        CountersOnLinkedPermanent linkedCounters =
                new CountersOnLinkedPermanent(create.counterType(), sourceId);
        CreateTokenEffect template = create.tokenTemplate();
        List<Ability> abilities = new ArrayList<>(template.profile().abilities());
        abilities.add(StaticAbility.of(new SetPowerToughnessToAmountEffect(linkedCounters, linkedCounters)));

        CreateTokenEffectHandler.createThenGoOn(entry, template.withAbilities(abilities), effect);
    }

    /** Remembers the tokens as created with the source ("tokens created with this enchantment"). */
    @Override
    public void goOnAfterCreation(GameData gameData, StackEntry entry, CardEffect effect, List<UUID> createdIds) {
        gameData.sourceCreatedTokens
                .computeIfAbsent(entry.getSourcePermanentId(), ignored -> ConcurrentHashMap.newKeySet())
                .addAll(createdIds);
    }
}
