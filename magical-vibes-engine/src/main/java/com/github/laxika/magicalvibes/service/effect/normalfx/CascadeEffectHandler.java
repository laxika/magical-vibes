package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CascadeEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Cascade (CR 702.85): "When you cast this spell, exile cards from the top of your library until you
 * exile a nonland card that costs less. You may cast it without paying its mana cost. Put the exiled
 * cards on the bottom of your library in a random order."
 *
 * <p>Digs the caster's library one card at a time until it exiles a qualifying card whose mana value
 * is strictly less than the cascade spell's mana value, then reuses the
 * {@link LibrarySearchDestination#CAST_WITHOUT_PAYING} flow (shared with Sunbird's Invocation) to
 * let the caster cast that single card without paying its mana cost and put the rest on the bottom in
 * a random order. If no such card is found, all exiled cards go to the bottom in a random order.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CascadeEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CascadeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CascadeEffect cascade = (CascadeEffect) effect;
        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        // A cascade granted by a cast trigger compares with the triggering spell's mana value, as it last existed on the
        // stack once it has left (CR 608.2h); a spell's own cascade with its own (CR 702.85a).
        int threshold = entry.getTriggeringCardId() != null
                ? amountEvaluationService.evaluate(gameData, new TargetSpellManaValue(),
                        AmountContext.forStackEntry(entry, null))
                : gameData.spellManaValueOf(entry.getCard(), entry.getXValue());

        if (deck.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.builder().text(sourceName).text(" (Cascade): " + playerName + "'s library is empty.")
                    .build());
            return;
        }

        // Exile from the top until a qualifying card with mana value < the cascade spell's mana value.
        List<Card> exiled = new ArrayList<>();
        Card hit = null;
        while (!deck.isEmpty()) {
            Card top = deck.removeFirst();
            exiled.add(top);
            gameData.rulesEvents.separately(() -> gameData.addToExile(controllerId, top,
                    cascade.deferCastUntilEndOfTurn() ? entry.getSourcePermanentId() : null));
            boolean qualifyingType = cascade.instantOrSorceryOnly()
                    ? top.hasType(CardType.INSTANT) || top.hasType(CardType.SORCERY)
                    : !top.hasType(CardType.LAND);
            boolean matchesFilter = predicateEvaluationService.matchesCardPredicate(
                    top, cascade.qualifyingCardFilter(), null, gameData, controllerId);
            if (qualifyingType && matchesFilter && gameData.manaValueOf(top) < threshold) {
                hit = top;
                break;
            }
        }

        log.info("Game {} - {} Cascade from {} (MV {}): exiled {} cards, hit={}",
                gameData.id, playerName, sourceName, threshold, exiled.size(),
                hit != null ? hit.getName() : "none");

        if (hit == null) {
            // Dug through the whole library without a qualifying card — bottom everything randomly.
            Collections.shuffle(exiled);
            exiled.forEach(card -> gameData.removeFromExile(card.getId()));
            deck.addAll(exiled);
            gameLogService.append(gameData, GameLog.builder().text(sourceName)
                    .text(" (Cascade): no nonland card with lesser mana value found. Exiled cards go to the"
                    + " bottom of the library in a random order.").build());
            return;
        }

        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + " cascades into ").card(hit).text(" (").text(sourceName).text(").").build());

        if (cascade.deferCastUntilEndOfTurn()) {
            gameData.grantExileCastPermission(new GameData.ExileCastPermission(
                    UUID.randomUUID(), entry.getSourcePermanentId(), controllerId, hit.getId(), true,
                    false, false, true));
            exiled.remove(hit);
            Collections.shuffle(exiled);
            exiled.forEach(card -> gameData.removeFromExile(card.getId()));
            deck.addAll(exiled);
            return;
        }

        // Reuse the shared cast-without-paying flow: cast the hit card for free (or decline), then put
        // the other exiled cards on the bottom of the library in a random order.
        String prompt = "Cascade — you may cast " + hit.getName() + " without paying its mana cost.";
        Card hitCard = hit;
        List<Card> remainingExiled = cascade.declinedCardStaysExiled()
                ? exiled.stream().filter(card -> card != hitCard).toList()
                : exiled;
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(controllerId, List.of(hit))
                        .reveals(true)
                        .canFailToFind(true)
                        .sourceCards(new ArrayList<>(remainingExiled))
                        .reorderRemainingToBottom(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.CAST_WITHOUT_PAYING)
                        // Cascade casts only if the resulting spell's mana value is less (CR 702.85a): a modal
                        // double-faced card's back face or a split card's half is judged as cast. Jodah's own text
                        // has no such clause: either face may be cast (its 2022-09-09 ruling).
                        .mayCastManaValueAtMost(cascade.declinedCardStaysExiled() ? null : threshold - 1)
                        .build(),
                prompt,
                true));
    }
}
