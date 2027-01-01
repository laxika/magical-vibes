package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenLinkedToCardsExiledThisWayEffect;
import com.github.laxika.magicalvibes.model.effect.LinkCreatedTokensToExiledCardsEffect;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Creates the token of a {@link CreateTokenLinkedToCardsExiledThisWayEffect} and links the cards the resolution's
 * {@link StepKind#EXILE} step exiled to every token the creation made (a doubler's included), through a
 * {@link LinkCreatedTokensToExiledCardsEffect} step: each one's "the exiled card" is those cards, and a copy of one of
 * them returns nothing. A token copy ({@link CreateTokenCopyOfTargetPermanentEffect}) is resolved as its own step before
 * the link step.
 */
@Component
public class CreateTokenLinkedToCardsExiledThisWayEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenLinkedToCardsExiledThisWayEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenLinkedToCardsExiledThisWayEffect) effect;
        List<UUID> exiledIds = List.copyOf(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds());
        int createdFrom = entry.getCreatedPermanentIds().size();
        LinkCreatedTokensToExiledCardsEffect link = new LinkCreatedTokensToExiledCardsEffect(createdFrom, exiledIds);
        // The creation is its own step, which may stop for a choice or its replacements' order (CR 616.1): the link step
        // follows it, once every token it made is known.
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(e.token(), link));
    }
}
