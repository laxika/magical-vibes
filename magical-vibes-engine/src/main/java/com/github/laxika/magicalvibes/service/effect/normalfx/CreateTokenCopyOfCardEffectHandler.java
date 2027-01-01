package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link CreateTokenCopyOfCardEffect}: the copies of every card its subject names (or of its fixed or
 * triggering card) are created as one ordered token creation event (CR 616.1). A card the subject no longer finds where
 * it was put (CR 400.7) is not copied, so "exile it. Create a token that's a copy of it" copies nothing when nothing was
 * exiled; the card exiled to pay the ability's cost is copied as it last existed in exile (CR 608.2h). A card in exile
 * face down has no characteristics to copy (CR 406.3a).
 */
@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfCardEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final TokenCopySupport tokenCopySupport;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var copyEffect = (CreateTokenCopyOfCardEffect) effect;
        CreateTokenCopyOfTargetPermanentEffect options = copyEffect.tokenCopyEffect();
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int copyCount = amountEvaluationService.evaluate(
                gameData, options.amount(), AmountContext.forStackEntry(entry, sourcePermanent));
        if (copyCount <= 0) {
            return;
        }
        if (copyEffect.cards() != null) {
            copyNamedCards(gameData, entry, copyEffect, copyCount);
            return;
        }
        Card sourceCard = copyEffect.sourceCard();
        if (sourceCard == null && entry.getTriggeringCardId() != null) {
            sourceCard = gameQueryService.findCardById(gameData, entry.getTriggeringCardId());
        }
        if (sourceCard == null) {
            return;
        }
        for (UUID tokenControllerId : tokenControllers(gameData, entry, copyEffect, options)) {
            tokenCopySupport.createTokenCopies(gameData, entry, Collections.nCopies(copyCount, sourceCard), tokenControllerId, options);
        }
    }

    /**
     * The copies of the cards the subject names, for each player who creates them.
     */
    private void copyNamedCards(GameData gameData, StackEntry entry, CreateTokenCopyOfCardEffect copyEffect,
                                int copyCount) {
        List<Card> named = subjectResolutionService.cards(gameData, entry, copyEffect, copyEffect.cards());
        if (named.isEmpty() && copyEffect.cards() instanceof CardSubject.ExiledAsCost
                && entry.getExiledCostCardSnapshot() != null) {
            named = List.of(entry.getExiledCostCardSnapshot());
        }
        if (named.isEmpty()) {
            return;
        }
        List<Card> sourceCards = new ArrayList<>();
        for (Card card : named) {
            sourceCards.addAll(Collections.nCopies(copyCount, copiedValues(gameData, card)));
        }
        CreateTokenCopyOfTargetPermanentEffect options = copyEffect.tokenCopyEffect();
        for (UUID tokenControllerId : tokenControllers(gameData, entry, copyEffect, options)) {
            tokenCopySupport.createTokenCopies(gameData, entry, sourceCards,
                    tokenControllerId, options);
        }
    }

    /**
     * What a copy of {@code card} copies: nothing of a card in exile face down, which has no characteristics
     * (CR 406.3a), else the card.
     */
    private static Card copiedValues(GameData gameData, Card card) {
        return gameData.isExiledFaceDown(card.getId()) ? Card.namedRuntimePlaceholder("") : card;
    }

    /**
     * Who creates the copies: each player the options' token controller subject names, in that order ("its controller
     * creates a token that's a copy of [card]", read as the permanent last existed, CR 608.2h); else the effect's
     * controller.
     */
    private List<UUID> tokenControllers(GameData gameData, StackEntry entry, CreateTokenCopyOfCardEffect copyEffect,
                                        CreateTokenCopyOfTargetPermanentEffect options) {
        if (options.tokenController() != null) {
            return subjectResolutionService.players(gameData, entry, copyEffect, options.tokenController());
        }
        return List.of(entry.getControllerId());
    }
}
