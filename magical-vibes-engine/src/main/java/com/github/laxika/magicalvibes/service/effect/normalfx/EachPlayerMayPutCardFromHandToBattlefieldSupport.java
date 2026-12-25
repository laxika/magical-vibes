package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayPutCardFromHandToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;

/**
 * Coordinates hand-to-battlefield choices in player order. The normal mode places all chosen
 * cards onto the battlefield as one simultaneous batch; a controller-first non-repeating mode
 * and the repeating mode place each choice immediately.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EachPlayerMayPutCardFromHandToBattlefieldSupport {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final AuraAttachmentService auraAttachmentService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    /**
     * Asks the next player of {@code process} who has a card to put, starting the next round when the last one of a
     * repeating effect put a card; when nobody is left to ask, puts the cards chosen so far onto the battlefield.
     *
     * @return whether a player was asked
     */
    public boolean beginNextChoice(GameData gameData, CardChoiceContext.EachPlayerMayPut process) {
        var effect = process.effect();
        List<UUID> players = process.remainingPlayerIds();
        for (int i = 0; i < players.size(); i++) {
            UUID playerId = players.get(i);
            List<Card> choices = matchingCards(gameData, playerId, effect);
            if (choices.isEmpty()) {
                continue;
            }
            boolean anyNumber = effect.anyNumber() && !effect.repeatUntilNoOne();
            interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(
                    anyNumber ? choices.size() : 1, playerId, choices,
                    GameText.plain(anyNumber
                            ? "You may put any number of " + effect.label()
                                    + " cards from your hand onto the battlefield."
                            : "You may put " + ResolutionCostPaymentService.withArticle(effect.label())
                                    + " card from your hand onto the battlefield."),
                    new CardChoiceContext.EachPlayerMayPut(players.subList(i + 1, players.size()),
                            process.chosenCardIds(), effect, process.cardName(), process.cardPutThisRound(),
                            process.startingPlayerId())));
            return true;
        }
        if (effect.repeatUntilNoOne()) {
            return process.cardPutThisRound() && beginNextChoice(gameData, new CardChoiceContext.EachPlayerMayPut(
                    roundOrder(gameData, effect, process.startingPlayerId()), List.of(), effect, process.cardName(),
                    false, process.startingPlayerId()));
        }
        putChosenCardsOntoBattlefield(gameData, process.chosenCardIds(), effect, process.cardName());
        return false;
    }

    /** Puts or notes the cards {@code player} chose in {@code process} and goes on with the next player. */
    public Epilogue continueWith(GameData gameData, Player player, CardChoiceContext.EachPlayerMayPut process,
                                 List<Card> cards) {
        boolean cardPutThisRound = process.cardPutThisRound();
        List<UUID> chosenCardIds = new ArrayList<>(process.chosenCardIds());
        for (Card card : cards) {
            if (process.putsAtOnce()) {
                cardPutThisRound |= putCardOntoBattlefield(gameData, player.getId(), card.getId(), process.cardName());
            } else {
                chosenCardIds.add(card.getId());
            }
        }
        var next = new CardChoiceContext.EachPlayerMayPut(process.remainingPlayerIds(), chosenCardIds,
                process.effect(), process.cardName(), cardPutThisRound, process.startingPlayerId());
        if (gameData.interaction.isAwaitingInput()) {
            // The card just put opened a prompt of its own (an as-enters choice or an Aura's host);
            // the next choice waits until it has been answered.
            gameData.pendingEachPlayerPutContinuation = next;
            return Epilogue.NEXT_PROMPT;
        }
        return beginNextChoice(gameData, next) ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
    }

    /** Moves one selected hand card immediately, as required by Hypergenesis's sequential flow. */
    private boolean putCardOntoBattlefield(GameData gameData, UUID playerId, UUID cardId,
                                          String cardName) {
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null) {
            return false;
        }

        Card chosenCard = hand.stream().filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
        if (chosenCard == null) {
            return false;
        }
        UUID attachmentId = null;
        if (chosenCard.isAura() && !chosenCard.isEnchantZone()) {
            List<UUID> hosts = auraHostIds(gameData, playerId, chosenCard);
            if (hosts.isEmpty() && !auraAttachmentService.hasNothingToEnchant(gameData, chosenCard, playerId)
                    && auraAttachmentService.enchantsGraveyardCard(chosenCard)) {
                battlefieldEntryBatchSupport.begin(gameData, List.of(
                        new BattlefieldEntryCard(playerId, playerId, chosenCard, Zone.HAND, null)));
                return true;
            }
            if (hosts.isEmpty()) {
                // An Aura with no legal host stays in its current zone (CR 303.4g).
                log.info("Game {} - {} stays in hand: no legal host", gameData.id, chosenCard.getName());
                return false;
            }
            if (hosts.size() > 1) {
                // CR 303.4f: the entering player chooses what the Aura enchants; the batch asks for the
                // host and then places the Aura, and the process continues once that choice is answered.
                battlefieldEntryBatchSupport.begin(gameData, List.of(
                        new BattlefieldEntryCard(playerId, playerId, chosenCard, Zone.HAND, null)));
                return true;
            }
            attachmentId = hosts.getFirst();
        }
        hand.remove(chosenCard);

        Permanent permanent = new Permanent(chosenCard, Zone.HAND);
        permanent.setAttachedTo(attachmentId);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, permanent,
                battlefieldEntryService.snapshotEnterTappedTypes(gameData), List.of());
        if (gameQueryService.findPermanentController(gameData, permanent.getId()) != null) {
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, playerId, chosenCard, null, false);
        }
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(playerId) + " puts ")
                .card(chosenCard)
                .text(" onto the battlefield (" + cardName + ").")
                .build());
        log.info("Game {} - Put chosen {} card onto the battlefield", gameData.id, chosenCard.getName());
        return true;
    }

    private List<UUID> auraHostIds(GameData gameData, UUID playerId, Card aura) {
        List<UUID> hosts = new ArrayList<>();
        if (!aura.isEnchantPlayer()) {
            gameData.forEachPermanent((controllerId, permanent) -> {
                if (!gameQueryService.cantBeEnchantedByOtherAuras(gameData, permanent)
                        && !gameQueryService.cantBeChosen(gameData, permanent)
                        && auraAttachmentService.canEnchant(gameData, aura, playerId, permanent)) {
                    hosts.add(permanent.getId());
                }
            });
        }
        for (UUID hostPlayerId : gameData.orderedPlayerIds) {
            if (auraAttachmentService.canEnchantPlayer(gameData, aura, playerId, hostPlayerId)) {
                hosts.add(hostPlayerId);
            }
        }
        return hosts;
    }

    private List<Card> matchingCards(GameData gameData, UUID playerId,
                                    EachPlayerMayPutCardFromHandToBattlefieldEffect effect) {
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null) {
            return List.of();
        }
        return hand.stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, effect.predicate(), card.getId(), gameData, playerId)
                        && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.HAND))
                .toList();
    }

    private List<UUID> apnapOrder(GameData gameData) {
        List<UUID> orderedPlayerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = orderedPlayerIds.indexOf(gameData.activePlayerId);
        if (activeIndex <= 0) {
            return orderedPlayerIds;
        }
        List<UUID> rotated = new ArrayList<>(orderedPlayerIds.subList(activeIndex, orderedPlayerIds.size()));
        rotated.addAll(orderedPlayerIds.subList(0, activeIndex));
        return rotated;
    }

    private List<UUID> roundOrder(GameData gameData,
                                  EachPlayerMayPutCardFromHandToBattlefieldEffect effect,
                                  UUID startingPlayerId) {
        if (!effect.startsWithController() || startingPlayerId == null) {
            return apnapOrder(gameData);
        }

        List<UUID> orderedPlayerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int startingIndex = orderedPlayerIds.indexOf(startingPlayerId);
        if (startingIndex <= 0) {
            return orderedPlayerIds;
        }
        List<UUID> rotated = new ArrayList<>(orderedPlayerIds.subList(startingIndex, orderedPlayerIds.size()));
        rotated.addAll(orderedPlayerIds.subList(0, startingIndex));
        return rotated;
    }

    private void putChosenCardsOntoBattlefield(GameData gameData, List<UUID> chosenCardIds,
                                                EachPlayerMayPutCardFromHandToBattlefieldEffect effect,
                                                String cardName) {
        if (chosenCardIds.isEmpty()) {
            return;
        }

        List<BattlefieldEntryCard> chosenCards = new ArrayList<>();
        for (UUID cardId : chosenCardIds) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                List<Card> hand = gameData.playerHands.get(playerId);
                if (hand == null) continue;
                Card card = hand.stream().filter(candidate -> candidate.getId().equals(cardId)).findFirst().orElse(null);
                if (card != null) {
                    chosenCards.add(new BattlefieldEntryCard(
                            playerId, playerId, card, Zone.HAND, null));
                    break;
                }
            }
        }
        battlefieldEntryBatchSupport.begin(gameData, chosenCards);
    }
}
