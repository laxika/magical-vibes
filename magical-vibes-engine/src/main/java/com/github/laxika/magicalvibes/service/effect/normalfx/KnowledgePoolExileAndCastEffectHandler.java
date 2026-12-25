package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.KnowledgePoolExileAndCastEffect;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgePoolExileAndCastEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ExileService exileService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return KnowledgePoolExileAndCastEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID kpPermanentId = entry.getSourcePermanentId();

        // Step 1: The triggered ability exists independently of its source (CR 113.7a). If Knowledge Pool
        // has already left the battlefield, its last known information is used: the spell is still exiled
        // with it and the choice still draws from the cards exiled with it.

        // Step 2: Find original spell on stack by card ID
        UUID originalSpellCardId = entry.getTriggeringCardId();
        StackEntry originalSpell = null;
        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(originalSpellCardId)) {
                originalSpell = se;
                break;
            }
        }

        if (originalSpell == null) {
            // "If the player does" fails — original spell already gone (countered or exiled by another KP)
            log.info("Game {} - Original spell no longer on stack, Knowledge Pool 'if the player does' fails", gameData.id);
            String logEntry = "Knowledge Pool's ability — original spell is no longer on the stack.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        // Step 3: Remove original spell from stack, add to KP pool + player exile
        // "that player" = the player who cast the original spell (not the KP controller)
        UUID castingPlayerId = entry.getTargetId();
        Card originalCard = originalSpell.getPhysicalCard();
        gameData.stack.remove(originalSpell);

        exileService.exileCard(gameData, castingPlayerId, originalCard, kpPermanentId);

        String playerName = gameData.playerIdToName.get(castingPlayerId);
        gameLogService.append(gameData, GameLog.textCardText(playerName + " exiles " , originalCard, " (Knowledge Pool)."));
        log.info("Game {} - {} exiles {} to Knowledge Pool", gameData.id, playerName, originalCard.getName());

        // Step 4: Collect eligible cards — nonland, not the just-exiled card, from KP's pool
        List<Card> eligible = gameData.getCardsExiledWith(kpPermanentId, entry.getCard()).stream()
                .filter(c -> !c.getId().equals(originalCard.getId()))
                .filter(c -> !c.hasType(CardType.LAND))
                .collect(Collectors.toList());

        if (eligible.isEmpty()) {
            String noChoiceLog = "Knowledge Pool — no other nonland cards exiled. " + playerName + " cannot cast a spell.";
            gameLogService.append(gameData, GameLog.text(noChoiceLog));
            log.info("Game {} - No eligible cards in Knowledge Pool for {}", gameData.id, playerName);
            return;
        }

        // Step 5: Present choice to the player
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, castingPlayerId, eligible,
                GameText.plain("Knowledge Pool — you may cast a nonland card without paying its mana cost."),
                new CardChoiceContext.CastOneWithoutPaying()));
    }
}
