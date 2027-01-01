package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AfterTokensCreatedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** Hands the rest of an effect that created tokens to that effect's own handler ({@link GoesOnAfterCreation}). */
@Component
public class AfterTokensCreatedEffectHandler implements NormalEffectHandlerBean {

    private final EffectHandlerRegistry registry;

    public AfterTokensCreatedEffectHandler(@Lazy EffectHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AfterTokensCreatedEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CardEffect creating = ((AfterTokensCreatedEffect) effect).effect();
        if (registry.getHandler(creating) instanceof GoesOnAfterCreation handler) {
            handler.goOnAfterCreation(gameData, entry, creating,
                    List.copyOf(entry.getResolutionResults().outcome(StepKind.CREATE_TOKEN).objectIds()));
        } else {
            throw new IllegalStateException("Nothing goes on after the tokens of " + creating);
        }
    }
}
