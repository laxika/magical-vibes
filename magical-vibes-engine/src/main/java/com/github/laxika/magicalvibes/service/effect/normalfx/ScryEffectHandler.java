package com.github.laxika.magicalvibes.service.effect.normalfx;


import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ScrycastCast;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryDecisionMaker;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final CastingPermissionService castingPermissionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ScryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ScryEffect e = (ScryEffect) effect;

        UUID controllerId = entry.getControllerId();
        boolean targetLibrary = e.player().declaresTarget();
        boolean controllerArranges = e.decisionMaker() == LibraryDecisionMaker.CONTROLLER;
        UUID libraryOwnerId = subjectResolutionService.player(gameData, entry, effect, e.player());
        if (libraryOwnerId == null) {
            if (controllerArranges && !targetLibrary) {
                // "Fateseal" with no opponent to name: there is no library to look at.
                return;
            }
            libraryOwnerId = controllerId;
        }
        UUID scryingPlayerId = controllerArranges ? controllerId : libraryOwnerId;
        // CR 701.29a: the controller arranging an opponent's (untargeted) library fateseals.
        boolean fateseal = !targetLibrary && !scryingPlayerId.equals(libraryOwnerId);
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);

        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int scryAmount = Math.max(0, amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, source)));

        // 701.22b: If a player is instructed to scry 0, no scry event occurs.
        if (scryAmount == 0) {
            return;
        }

        int count = Math.min(scryAmount, deck.size());

        // 701.22d: Empty library — scry event still occurs (triggers would fire), but nothing to interact with.
        if (count == 0) {
            String logMsg = targetLibrary
                    ? gameData.playerIdToName.get(controllerId) + " looks at the top " + scryAmount
                            + " cards of " + libraryName(gameData, controllerId, libraryOwnerId)
                            + ", but it is empty."
                    : fateseal
                    ? gameData.playerIdToName.get(scryingPlayerId) + " fateseals " + scryAmount + ", but "
                            + gameData.playerIdToName.get(libraryOwnerId) + "'s library is empty."
                    : gameData.playerIdToName.get(scryingPlayerId) + " scries " + scryAmount
                            + " but their library is empty.";
            gameLogService.append(gameData, GameLog.text(logMsg));
            if (e.causesScryTriggers()) {
                gameData.scried(scryingPlayerId, 0, 0);
            }
            return;
        }

        List<Card> topCards = new ArrayList<>(deck.subList(0, count));
        deck.subList(0, count).clear();

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.Scry(scryingPlayerId, topCards, false, libraryOwnerId, e.causesScryTriggers(),
                        e.causesScryTriggers() ? scrycastCardIndices(gameData, scryingPlayerId, topCards) : List.of()));

        String logMsg = targetLibrary
                ? gameData.playerIdToName.get(controllerId) + " looks at the top " + count
                        + " cards of " + libraryName(gameData, controllerId, libraryOwnerId) + "."
                : fateseal
                ? gameData.playerIdToName.get(scryingPlayerId) + " fateseals " + count + " card(s) of "
                        + gameData.playerIdToName.get(libraryOwnerId) + "'s library."
                : gameData.playerIdToName.get(scryingPlayerId)
                        + (e.causesScryTriggers() ? " scries " + count + "."
                        : " chooses whether to put the revealed card on the top or bottom of their library.");
        gameLogService.append(gameData, GameLog.text(logMsg));
        if (targetLibrary) {
            log.info("Game {} - {} looks at {} cards of {}", gameData.id,
                    gameData.playerIdToName.get(controllerId), count,
                    libraryName(gameData, controllerId, libraryOwnerId));
        } else if (fateseal) {
            log.info("Game {} - {} fateseals {} card(s) of {}'s library", gameData.id,
                    gameData.playerIdToName.get(scryingPlayerId), count, gameData.playerIdToName.get(libraryOwnerId));
        } else {
            log.info("Game {} - {} scries {}", gameData.id, gameData.playerIdToName.get(scryingPlayerId), count);
        }
    }

    /**
     * The scried cards the scrying player may cast with Scrycast. That cast is made while the scry's spell or ability
     * resolves (CR 608.2g), so it is offered only when nothing prohibits the player from casting the card then
     * (CR 601.3): Rule of Law, Grand Abolisher or Teferi, Time Raveler stop it as they stop any resolution cast.
     */
    private List<Integer> scrycastCardIndices(GameData gameData, UUID playerId, List<Card> cards) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            if (card.getCastingOption(ScrycastCast.class).isPresent()
                    && castingPermissionService.canCastDuringResolution(gameData, playerId, card)) {
                indices.add(i);
            }
        }
        return indices;
    }

    private static String libraryName(GameData gameData, UUID controllerId, UUID libraryOwnerId) {
        return controllerId.equals(libraryOwnerId)
                ? "their library"
                : gameData.playerIdToName.get(libraryOwnerId) + "'s library";
    }
}
