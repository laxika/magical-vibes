package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsAndMayCastSpellsEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Resolves fixed-count top-library effects that offer any number of exiled spells for free. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTopCardsAndMayCastSpellsEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final ExileService exileService;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTopCardsAndMayCastSpellsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileTopCardsAndMayCastSpellsEffect) effect;
        int count = e.dynamicCount() == null
                ? e.count()
                : Math.max(0, amountEvaluationService.evaluate(gameData, e.dynamicCount(),
                        AmountContext.forStackEntry(entry, null)));
        if (count <= 0) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (e.trackWithSource() && sourcePermanentId == null) {
            return;
        }

        int manaValueLimit = e.manaValueLimit() == null
                ? Integer.MAX_VALUE
                : Math.max(0, amountEvaluationService.evaluate(gameData, e.manaValueLimit(),
                        AmountContext.forStackEntry(entry, null)));
        List<UUID> castableSpellIds = new ArrayList<>();
        List<UUID> playableLandIds = new ArrayList<>();
        List<UUID> exiledCardIds = new ArrayList<>();
        List<UUID> uncastCardsToHandIds = new ArrayList<>();
        List<UUID> uncastCardsToBottomIds = new ArrayList<>();

        if (e.putUncastCardsIntoHand() || e.uncastCardsToHandFilter() != null) {
            gameData.pendingExileFreeCastRemainderToHand.clear();
        }
        if (e.putUncastCardsOnBottomRandom() || e.uncastCardsToHandFilter() != null) {
            gameData.pendingExileFreeCastRemainderToLibraryBottom.clear();
        }

        for (UUID playerId : subjectResolutionService.players(gameData, entry, e, e.player())) {
            List<Card> deck = gameData.playerDecks.get(playerId);
            String playerName = gameData.playerIdToName.get(playerId);
            for (int i = 0; i < count && deck != null && !deck.isEmpty(); i++) {
                Card card = deck.removeFirst();
                if (e.trackWithSource()) {
                    if (e.faceDown()) {
                        exileService.exileCardFaceDown(gameData, playerId, card, sourcePermanentId);
                    } else {
                        exileService.exileCard(gameData, playerId, card, sourcePermanentId);
                    }
                } else {
                    gameData.addToExile(playerId, card);
                }
                exiledCardIds.add(card.getId());
                if (e.uncastCardsToHandFilter() != null) {
                    if (predicateEvaluationService.matchesCardPredicate(
                            card, e.uncastCardsToHandFilter(), entry.getCard().getId(), gameData)) {
                        uncastCardsToHandIds.add(card.getId());
                    } else {
                        uncastCardsToBottomIds.add(card.getId());
                    }
                }
                gameLogService.append(gameData, e.faceDown()
                        ? GameLog.text(playerName + " exiles a card face down from the top of their library.")
                        : GameLog.builder()
                                .text(playerName + " exiles ")
                                .card(card)
                                .text(" from the top of their library.")
                                .build());

                boolean playableLand = e.playLands() && ExileFreeCastQueueSupport.hasLandFace(card);
                if (offer(gameData, e, entry, card, manaValueLimit) || playableLand) {
                    castableSpellIds.add(card.getId());
                }
                if (playableLand) {
                    playableLandIds.add(card.getId());
                }
            }
        }

        if (e.trackWithSource() && sourcePermanentId != null) {
            for (Card earlier : gameData.getCardsExiledWith(sourcePermanentId, entry.getCard())) {
                if (exiledCardIds.contains(earlier.getId()) || castableSpellIds.contains(earlier.getId())) {
                    continue;
                }
                if (offer(gameData, e, entry, earlier, manaValueLimit)) {
                    castableSpellIds.add(earlier.getId());
                }
            }
        }

        if (e.normalCost()) {
            for (UUID cardId : castableSpellIds) {
                var exiled = gameData.findExiledCard(cardId);
                if (exiled == null) continue;
                gameData.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                        exiled.card(), controllerId,
                        List.of(new com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithNormalCostEffect(
                                UUID.randomUUID(), false)), GameText.builder()
                                        .text("Play ")
                                        .ref(FaceDownVisibility.ref(gameData, exiled.card()))
                                        .text("?")
                                        .build(), cardId));
            }
            return;
        }
        if (e.uncastCardsToHandFilter() != null) {
            exileFreeCastQueueSupport.queueRemainderToLibraryBottom(gameData, uncastCardsToBottomIds);
            gameData.pendingExileFreeCastRemainderToHand.addAll(uncastCardsToHandIds);
        } else if (e.putUncastCardsOnBottomRandom()) {
            exileFreeCastQueueSupport.queueRemainderToLibraryBottom(gameData, exiledCardIds);
        }
        if (e.putUncastCardsIntoHand() && e.uncastCardsToHandFilter() == null) {
            gameData.pendingExileFreeCastRemainderToHand.addAll(exiledCardIds);
        }

        if (castableSpellIds.isEmpty()) {
            if (e.putUncastCardsOnBottomRandom()) {
                exileFreeCastQueueSupport.putRemainderIntoLibraryBottom(gameData);
            }
            if (e.putUncastCardsIntoHand()) {
                exileFreeCastQueueSupport.putRemainderIntoOwnersHands(gameData);
            }
            log.info("Game {} - {} found no spells among the exiled cards", gameData.id, entry.getCard().getName());
            return;
        }

        int maxCastCount = Math.min(e.maxCastCount(), castableSpellIds.size());
        if (maxCastCount <= 0) {
            return;
        }

        if (e.playLands()) {
            gameData.pendingFreeCastLandPlayIds.addAll(playableLandIds);
            interactionHandlerRegistry.begin(gameData,
                    PendingInteraction.CardPick.upTo(maxCastCount, controllerId,
                            gameData.exiledCards(castableSpellIds),
                            GameText.plain(e.maxCastCount() == Integer.MAX_VALUE
                                    ? "You may play lands and cast spells from among the exiled cards without "
                                            + "paying their mana costs."
                                    : maxCastCount == 1
                                    ? "You may play one of the exiled cards without paying its mana cost."
                                    : "You may play up to " + maxCastCount
                                            + " of the exiled cards without paying their mana costs."),
                            new CardChoiceContext.CastWithoutPaying()));
            return;
        }
        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.upTo(maxCastCount, controllerId, gameData.exiledCards(castableSpellIds),
                        GameText.plain("You may cast up to " + maxCastCount
                                + " of these spells without paying their mana costs."
                                + (e.totalManaValueLimit() == null ? ""
                                : " Their total mana value can't exceed " + e.totalManaValueLimit() + ".")),
                        new CardChoiceContext.CastWithoutPaying(e.totalManaValueLimit(), null)));
        log.info("Game {} - {} awaiting cast choices for {} exiled spells",
                gameData.id, entry.getCard().getName(), castableSpellIds.size());
    }

    private static boolean isSpell(Card card) {
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
            return true;
        }
        return card.getType().isPermanentType() && !card.hasType(CardType.LAND);
    }

    /**
     * Whether an exiled card is offered: as the card or its Adventure, each judged by its own characteristics against
     * the filter and the mana value limit (CR 716.3a). A free cast marks which faces the queue may cast
     * ({@link ExileFreeCastQueueSupport#offerFaces}); a cast at its normal cost chooses its face as it is cast.
     */
    private boolean offer(GameData gameData, ExileTopCardsAndMayCastSpellsEffect effect, StackEntry entry, Card card,
                          int manaValueLimit) {
        java.util.function.Predicate<Card> faceFits = face -> isCastable(gameData, face, effect, entry)
                && gameData.manaValueOf(face) <= manaValueLimit;
        if (effect.normalCost()) {
            return faceFits.test(card) || card.hasInsetSpell()
                    && card.getBackFaceCard() != null && faceFits.test(card.getBackFaceCard());
        }
        return exileFreeCastQueueSupport.offerFaces(gameData, card, faceFits);
    }

    private boolean isCastable(GameData gameData, Card card, ExileTopCardsAndMayCastSpellsEffect effect, StackEntry entry) {
        return (isSpell(card) || effect.normalCost() && card.hasType(CardType.LAND))
                && (effect.castFilter() == null
                || predicateEvaluationService.matchesCardPredicate(card, effect.castFilter(), entry.getCard().getId(), gameData));
    }
}
