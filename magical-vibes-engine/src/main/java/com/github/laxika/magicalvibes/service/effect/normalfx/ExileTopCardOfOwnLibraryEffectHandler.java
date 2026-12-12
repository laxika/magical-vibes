package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Each player the effect names exiles the top card (or the effect's count of cards) of their library, in APNAP order;
 * the count is evaluated once, with the source as it is or last was. When the effect tracks the card
 * with its source, the card is linked to that exile ability, so it is not treated as the source's imprint: a permanent
 * that copies the source (Dermotaxi copying Rona) must not borrow it as the imprinted card. Records the
 * {@link StepKind#EXILE} step (the cards and their owners, or nothing on empty libraries). With an exiler
 * ({@link ExileTopCardOfOwnLibraryEffect#exiledBy}) that player exiles from each named library and is recorded as each
 * card's exiler, the one who may look at it when the effect lets them (CR 406.3).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTopCardOfOwnLibraryEffectHandler implements NormalEffectHandlerBean {

    private static final String EXILE_ABILITY_LINK = "exile-top-card-of-own-library";

    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTopCardOfOwnLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileTopCardOfOwnLibraryEffect) effect;
        entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        if (e.allButBottom() != null) {
            exileAllButBottom(gameData, entry, e);
            return;
        }
        int count = amountEvaluationService.evaluate(gameData, e.count(), AmountContext.forStackEntry(entry, source));
        if (count <= 0) {
            return;
        }
        UUID exilerId = e.exiler() == null ? null
                : subjectResolutionService.player(gameData, entry, effect, e.exiler());
        if (e.exiler() != null && exilerId == null) {
            return;
        }
        for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, e.player())) {
            UUID exiler = exilerId != null ? exilerId : playerId;
            List<Card> deck = gameData.playerDecks.get(playerId);
            if (deck == null || deck.isEmpty()) {
                exileTopCard(gameData, entry, e, playerId, exiler);
                continue;
            }
            for (int i = 0; i < count && !deck.isEmpty(); i++) {
                exileTopCard(gameData, entry, e, playerId, exiler);
            }
        }
    }

    /**
     * "Each player exiles all but the bottom N cards of their library": each named player exiles their library's top
     * cards until N are left, nothing from a library of N or fewer; one log line per player that exiled any.
     */
    private void exileAllButBottom(GameData gameData, StackEntry entry, ExileTopCardOfOwnLibraryEffect e) {
        for (UUID playerId : subjectResolutionService.players(gameData, entry, e, e.player())) {
            List<Card> deck = gameData.playerDecks.get(playerId);
            int toExile = deck == null ? 0 : deck.size() - e.allButBottom();
            if (toExile <= 0) {
                continue;
            }
            List<Card> exiled = List.copyOf(deck.subList(0, toExile));
            deck.subList(0, toExile).clear();
            for (Card card : exiled) {
                if (e.faceDown()) {
                    exileService.exileCardFaceDown(gameData, playerId, card, null, playerId);
                } else {
                    exileService.exileCard(gameData, playerId, card);
                }
            }
            entry.addToStep(StepKind.EXILE,
                    StepOutcome.ofObjects(exiled.stream().map(Card::getId).toList(), List.of(playerId)));
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " exiles "
                    + toExile + " card" + (toExile == 1 ? "" : "s") + " from the top of their library"
                    + (e.faceDown() ? " face down." : ".")));
        }
    }

    private void exileTopCard(GameData gameData, StackEntry entry, ExileTopCardOfOwnLibraryEffect e, UUID playerId,
                              UUID exilerId) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);
        String exilerName = gameData.playerIdToName.get(exilerId);
        String library = exilerId.equals(playerId) ? "their library" : playerName + "'s library";

        if (deck == null || deck.isEmpty()) {
            if (e.trackWithSource() && entry.getSourcePermanentId() != null) {
                gameData.setImprintedCard(entry.getCard(), null);
            }
            gameLogService.append(gameData, GameLog.text(playerName + "'s library is empty — nothing to exile."));
            return;
        }

        Card topCard = deck.removeFirst();

        if (e.trackWithSource() && entry.getSourcePermanentId() != null) {
            exileService.exileCard(gameData, playerId, topCard, entry.getSourcePermanentId());
            synchronized (gameData.exiledCards) {
                gameData.exiledCards.replaceAll(exiled -> exiled.card().getId().equals(topCard.getId())
                        ? exiled.withAbilityLink(EXILE_ABILITY_LINK) : exiled);
            }
            gameData.setImprintedCard(entry.getCard(), topCard);
        } else if (e.faceDown()) {
            UUID sourceId = e.linkedToSource() ? linkedSourceId(entry) : null;
            exileService.exileCardFaceDown(gameData, playerId, topCard, sourceId, exilerId);
        } else if (e.linkedToSource() && linkedSourceId(entry) != null) {
            if (e.exiler() != null) {
                exileService.exileCard(gameData, playerId, topCard, linkedSourceId(entry), exilerId);
            } else {
                exileService.exileCard(gameData, playerId, topCard, linkedSourceId(entry));
            }
        } else {
            exileService.exileCard(gameData, playerId, topCard);
        }
        if (e.exilerMayLook()) {
            gameData.grantExileLookPermission(topCard.getId(), exilerId);
        }

        entry.addToStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(topCard.getId()), List.of(playerId)));
        if (e.faceDown()) {
            // A card exiled face down is seen only by who may look at it (CR 406.3): the line doesn't name it.
            gameLogService.append(gameData, GameLog.text(exilerName
                    + " exiles the top card of " + library + " face down."));
            return;
        }
        gameLogService.append(gameData, GameLog.textCardText(exilerName + " exiles ", topCard,
                " from the top of " + library + "."));
        log.info("Game {} - {} exiles {} from library top", gameData.id, exilerName, topCard.getName());
    }

    /**
     * The object a linked exile is "exiled with": the entry's source permanent, or, for an ability of a face-up plane or
     * phenomenon in the command zone, that planar object (CR 607.2a).
     */
    private static UUID linkedSourceId(StackEntry entry) {
        if (entry.getSourcePermanentId() != null) {
            return entry.getSourcePermanentId();
        }
        return entry.getSourcePlanarObject() == null ? null : entry.getSourcePlanarObject().getId();
    }
}
