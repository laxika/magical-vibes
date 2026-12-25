package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LudevicCopySupport;
import com.github.laxika.magicalvibes.service.input.MayCopyHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A chosen exiled card is copied, or remembered by the permanent it is exiled with. */
@Component
@RequiredArgsConstructor
public class CopiedCardContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final GameQueryService gameQueryService;
    private final MayCopyHandlerService mayCopyHandlerService;
    private final LudevicCopySupport ludevicCopySupport;

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.CopyExiledCard.class, CardChoiceContext.EnterAsCopy.class,
                CardChoiceContext.RememberExiledCard.class, CardChoiceContext.BecomeCopyWithCounters.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext context, List<Card> chosen) {
        UUID cardId = chosen.getFirst().getId();
        // Rechecks the answer; the offered cards were read under the copy effect of the ability that asked.
        boolean available = switch (context) {
            case CardChoiceContext.CopyExiledCard copy -> isExiledFaceUpWith(gameData, cardId, copy.sourcePermanentId())
                    && gameData.pendingEffectResolutionEntry != null;
            case CardChoiceContext.EnterAsCopy ignored -> mayCopyHandlerService.isOpenCardCopyCandidate(gameData, cardId);
            case CardChoiceContext.RememberExiledCard remember ->
                    isExiledFaceUpWith(gameData, cardId, remember.sourcePermanentId())
                            && gameQueryService.findPermanentById(gameData, remember.sourcePermanentId()) != null;
            default -> true;
        };
        if (!available) {
            throw new IllegalStateException("Chosen card is no longer available");
        }
    }

    private static boolean isExiledFaceUpWith(GameData gameData, UUID cardId, UUID sourcePermanentId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        return exiled != null && !exiled.faceDown() && sourcePermanentId.equals(exiled.sourcePermanentId());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        Card chosen = cards.getFirst();
        switch (context) {
            case CardChoiceContext.CopyExiledCard ignored -> {
                gameData.pendingEffectResolutionEntry.setTargetId(chosen.getId());
                gameData.rerunCurrentEffectAfterInteraction = false;
            }
            case CardChoiceContext.EnterAsCopy ignored -> {
                mayCopyHandlerService.finishCloneEntryFromCard(gameData, chosen);
                return Epilogue.NONE;
            }
            case CardChoiceContext.RememberExiledCard remember -> gameQueryService
                    .findPermanentById(gameData, remember.sourcePermanentId())
                    .setLinkedChoice(LinkedChoice.CHOSEN_EXILED_CARD, chosen.getId(), remember.scope());
            case CardChoiceContext.BecomeCopyWithCounters copy -> {
                Permanent permanent = gameQueryService.findPermanentById(gameData, copy.permanentId());
                if (permanent != null) {
                    ludevicCopySupport.applyCopy(permanent, chosen, copy.counters());
                }
            }
            default -> throw new IllegalStateException("Not a choice of a card to copy: " + context);
        }
        return Epilogue.FINISH;
    }
}
