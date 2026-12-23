package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingReturnExiledWithSourceCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoHandEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Puts one card the controller owns exiled "with" the source permanent into their hand. With a
 * single exiled card it goes directly to hand; with several, the controller chooses which one via a
 * {@code LIBRARY_REVEAL_CHOICE} routed by {@link PendingReturnExiledWithSourceCard}. Used by Endless
 * Horizons's upkeep trigger (wrapped in {@code MayEffect}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PutCardExiledWithSourceIntoHandEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final com.github.laxika.magicalvibes.service.event.GameMutationCoordinator mutationCoordinator;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCardExiledWithSourceIntoHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutCardExiledWithSourceIntoHandEffect returnEffect = (PutCardExiledWithSourceIntoHandEffect) effect;
        // "One of those cards with that name": the names of the card the trigger event was about, read now.
        List<String> requiredNames = returnEffect.sameNameAsTriggeringCard()
                ? AmountEvaluationService.triggeringCardNames(gameData, entry) : null;
        if (returnEffect.sameNameAsTriggeringCard() && requiredNames.isEmpty()) return;
        var filter = returnEffect.filter();
        UUID controllerId = entry.getControllerId();
        UUID sourcePermanentId = resolveSourcePermanentId(gameData, entry);
        String controllerName = gameData.playerIdToName.get(controllerId);
        String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        if (sourcePermanentId == null) return;

        List<Card> matching = gameData.exiledCards.stream()
                .filter(e -> e.exiledWith(sourcePermanentId, entry.getCard())
                        && (returnEffect.toOwnersHand() || controllerId.equals(e.ownerId())))
                .map(com.github.laxika.magicalvibes.model.ExiledCardEntry::card)
                .filter(c -> (requiredNames == null || CardNames.share(requiredNames, CardNames.of(c)))
                        && (filter == null || predicateEvaluationService.matchesCardPredicate(
                        c, filter, entry.getCard().getId(), gameData, controllerId)))
                .toList();

        if (matching.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(controllerName + " has no cards exiled with " + sourceName + "."));
            return;
        }

        // Cards of one name leave "one of those cards with that name" no decision: the first is taken without prompting.
        // A spell or a card with every card name can match cards that differ.
        if (matching.size() == 1 || requiredNames != null
                && matching.stream().map(CardNames::of).distinct().count() == 1) {
            Card card = matching.getFirst();
            putIntoHand(gameData, controllerId, card, returnEffect.toOwnersHand());
            return;
        }

        gameData.queueInteraction(new PendingReturnExiledWithSourceCard(
                false, null, null, false, false, false, null, returnEffect.toOwnersHand()));
        List<UUID> validIds = matching.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, new ArrayList<>(matching), validIds,
                false, true, false, false, false, 0, null, 1,
                "Choose a card exiled with " + sourceName + " to put into your hand.", 1, false));
        mutationCoordinator.invalidateAllPlayerViews(gameData);

        log.info("Game {} - {} chooses from {} cards exiled with {}",
                gameData.id, controllerName, matching.size(), sourceName);
    }

    /**
     * {@code playerId} puts the exiled {@code card} into its owner's hand ({@code toOwnersHand}) or into their own: the
     * only card there was, or the one they chose. A card exiled face down is named in no log line, since nobody may
     * look at it in the hand it goes to but that hand's player (CR 406.3, 402.3).
     */
    public void putIntoHand(GameData gameData, UUID playerId, Card card, boolean toOwnersHand) {
        ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
        UUID handPlayerId = toOwnersHand && exiled != null ? exiled.ownerId() : playerId;
        boolean faceDown = exiled != null && exiled.faceDown();
        gameData.removeFromExile(card.getId());
        gameData.addCardToHand(handPlayerId, card);
        String playerName = gameData.playerIdToName.get(playerId);
        String destination = " from exile into " + (handPlayerId.equals(playerId)
                ? "their hand." : gameData.playerIdToName.get(handPlayerId) + "'s hand.");
        gameLogService.append(gameData, faceDown
                ? GameLog.text(playerName + " puts a face-down card" + destination)
                : GameLog.textCardText(playerName + " puts ", card, destination));
        log.info("Game {} - {} returns {} from exile to hand", gameData.id, playerName, card.getName());
    }

    /**
     * An activated ability's stack entry carries no source permanent id (only triggered abilities
     * do), so fall back to the battlefield permanent whose card is the ability's source card —
     * Gustha's Scepter returns an exiled card with a {@code {T}} ability.
     */
    private UUID resolveSourcePermanentId(GameData gameData, StackEntry entry) {
        if (entry.getSourcePermanentId() != null) return entry.getSourcePermanentId();
        List<com.github.laxika.magicalvibes.model.Permanent> battlefield =
                gameData.playerBattlefields.get(entry.getControllerId());
        if (battlefield == null) return null;
        for (var p : battlefield) {
            if (p.getCard() == entry.getCard()) return p.getId();
        }
        return null;
    }
}
