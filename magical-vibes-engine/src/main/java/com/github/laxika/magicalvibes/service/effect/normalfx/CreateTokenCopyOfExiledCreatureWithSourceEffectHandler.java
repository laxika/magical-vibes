package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfExiledCreatureWithSourceEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Collections;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfExiledCreatureWithSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final TokenCopySupport tokenCopySupport;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfExiledCreatureWithSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null) {
            return;
        }

        UUID chosenCardId = entry.getTargetId();
        if (chosenCardId != null) {
            entry.setTargetId(null);
            ExiledCardEntry chosen = gameData.findExiledCard(chosenCardId);
            if (isEligible(gameData, chosen, sourcePermanentId, anyExiledCard(effect))) {
                createTokenCopy(gameData, entry, effect, chosen.card());
            }
            return;
        }

        List<ExiledCardEntry> eligible = eligibleCards(gameData, entry, sourcePermanentId, anyExiledCard(effect));
        if (eligible.isEmpty()) {
            return;
        }
        if (eligible.size() == 1) {
            createTokenCopy(gameData, entry, effect, eligible.getFirst().card());
            return;
        }

        gameData.rerunCurrentEffectAfterInteraction = true;
        GameText sourceName = entry.getCard() == null
                ? GameText.plain("the source permanent") : GameText.of(FaceDownVisibility.ref(gameData, entry));
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(
                entry.getControllerId(), eligible.stream().map(ExiledCardEntry::card).toList(),
                GameText.builder()
                        .text(anyExiledCard(effect) ? "Choose a card exiled with " : "Choose a creature card exiled with ")
                        .append(sourceName).text(" to copy.").build(),
                new CardChoiceContext.CopyExiledCard(sourcePermanentId)));
    }

    private List<ExiledCardEntry> eligibleCards(GameData gameData, StackEntry entry,
                                                  UUID sourcePermanentId, boolean anyExiledCard) {
        return gameData.getExiledWithEntries(sourcePermanentId, entry.getCard()).stream()
                .filter(exiled -> isEligible(gameData, exiled, sourcePermanentId, anyExiledCard))
                .toList();
    }

    private static boolean anyExiledCard(CardEffect effect) {
        return ((CreateTokenCopyOfExiledCreatureWithSourceEffect) effect).anyExiledCard();
    }

    private boolean isEligible(GameData gameData, ExiledCardEntry exiled, UUID sourcePermanentId, boolean anyExiledCard) {
        return exiled != null
                && sourcePermanentId.equals(exiled.sourcePermanentId())
                && !exiled.faceDown()
                && (anyExiledCard || gameQueryService.cardHasType(exiled.card(), CardType.CREATURE, gameData));
    }

    private void createTokenCopy(GameData gameData, StackEntry entry, CardEffect effect, Card card) {
        CreateTokenCopyOfExiledCreatureWithSourceEffect copyEffect =
                (CreateTokenCopyOfExiledCreatureWithSourceEffect) effect;
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int copyCount = amountEvaluationService.evaluate(
                gameData, copyEffect.tokenCopyEffect().amount(), AmountContext.forStackEntry(entry, sourcePermanent));
        if (copyCount <= 0) {
            return;
        }
        tokenCopySupport.createTokenCopies(gameData, entry, Collections.nCopies(copyCount, card), sourcePermanent,
                copyEffect.tokenCopyEffect());
    }
}
