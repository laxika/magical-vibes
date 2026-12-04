package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RandomPlayerThenFightsTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Resolves Strax's random-player reflexive fight ability. */
@Component
@RequiredArgsConstructor
public class RandomPlayerThenFightsTargetCreatureEffectHandler implements NormalEffectHandlerBean {

    /** "[This creature] fights another target creature that player controls": the reflexive ability's fight. */
    private static final FightEffect FIGHT_ANOTHER_CREATURE_THAT_PLAYER_CONTROLS = FightEffect.fightsTarget(
            Subjects.source(), new PermanentAllOfPredicate(List.of(
                    new PermanentControlledByTriggeringPlayerPredicate(),
                    new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()))));

    private final QueueReflexiveAbilityEffectHandler queueReflexiveAbilityEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RandomPlayerThenFightsTargetCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        if (gameData.orderedPlayerIds.isEmpty()) {
            return;
        }

        var selectedPlayerId = gameData.orderedPlayerIds.get(
                ThreadLocalRandom.current().nextInt(gameData.orderedPlayerIds.size()));
        // "That player" of the reflexive ability is the player chosen at random, recorded as its triggering player.
        queueReflexiveAbilityEffectHandler.resolve(gameData, entry,
                new QueueReflexiveAbilityEffect(FIGHT_ANOTHER_CREATURE_THAT_PLAYER_CONTROLS),
                record -> record.setTriggeringPlayerId(selectedPlayerId));
    }
}
