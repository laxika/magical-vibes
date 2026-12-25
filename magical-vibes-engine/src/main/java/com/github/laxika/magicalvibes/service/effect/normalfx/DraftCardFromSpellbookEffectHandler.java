package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DraftCardFromSpellbookEffectHandler implements NormalEffectHandlerBean {

    private final CardCatalog cardCatalog;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DraftCardFromSpellbookEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var draft = (DraftCardFromSpellbookEffect) effect;
        entry.recordStep(StepKind.CONJURE, StepOutcome.NONE);
        UUID draftPlayerId = subjectResolutionService.player(gameData, entry, effect, draft.player());
        if (draftPlayerId == null) {
            return;
        }
        offer(gameData, draft, draftPlayerId, entry.getControllerId(),
                GameText.of(FaceDownVisibility.ref(gameData, entry)), draft.drafts() - 1);
    }

    /**
     * Offers {@code draft}'s cards to {@code draftPlayerId}, the draft's prompt ending its step; {@code draftsLeft} more
     * drafts follow from {@code SpellbookCardContinuation} as each is answered. A spellbook with no
     * implemented card offers nothing.
     *
     * @return whether a prompt began
     */
    public boolean offer(GameData gameData, DraftCardFromSpellbookEffect draft, UUID draftPlayerId, UUID controllerId,
                      GameText sourceCardName, int draftsLeft) {
        List<Card> spellbook = draft.spellbook().stream()
                .map(reference -> cardCatalog.createCardIfImplemented(
                        reference.setCode(), reference.collectorNumber()))
                .filter(card -> card != null)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        if (spellbook.isEmpty()) {
            return false;
        }

        Collections.shuffle(spellbook);
        List<Card> offeredCards = draft.conjure()
                ? spellbook
                : new ArrayList<>(spellbook.subList(0, Math.min(3, spellbook.size())));

        offeredCards.forEach(card -> card.setOwnerId(draftPlayerId));

        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(controllerId)
                        + (draft.conjure() ? " conjures" : " drafts") + " a card from ")
                .text(sourceCardName).text("'s spellbook.").build());
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(draftPlayerId, offeredCards,
                GameText.builder().text("Choose a card from ").append(sourceCardName).text("'s spellbook.").build(),
                new CardChoiceContext.DraftSpellbookCard(draft, sourceCardName, draftsLeft)));
        return true;
    }
}
