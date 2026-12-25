package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Resolves an until-nonland library dig and free-cast choice. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffectHandler
        implements NormalEffectHandlerBean, ChosenOpponentContinuation<ChosenOpponentFollowUp.SetExiledCardAside> {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final ChosenOpponentSupport chosenOpponentSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffect exileEffect =
                (EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffect) effect;
        UUID controllerId = entry.getControllerId();
        String sourceName = entry.getCard().getName();
        List<UUID> castableSpellIds = new ArrayList<>();
        List<UUID> nonlandCardIds = new ArrayList<>();
        List<UUID> adventureLandIds = new ArrayList<>();

        for (UUID playerId : subjectResolutionService.players(gameData, entry, exileEffect, exileEffect.players())) {
            List<Card> library = gameData.playerDecks.get(playerId);
            while (library != null && !library.isEmpty()) {
                Card card = library.removeFirst();
                gameData.rulesEvents.separately(() -> gameData.addToExile(playerId, card));
                gameLogService.append(gameData, GameLog.builder()
                        .text(gameData.playerIdToName.get(playerId) + " exiles ")
                        .card(card)
                        .text(" from the top of their library (" + sourceName + ").")
                        .build());

                // Either face of an adventurer or modal double-faced card may be the spell cast (CR 716.3a, 712.8c);
                // a land card's Adventure is offered without stopping the exiling.
                boolean offered = !exileEffect.opponentChoosesCard()
                        && exileFreeCastQueueSupport.offerFaces(gameData, card,
                        EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffectHandler::isSpell);
                if (card.hasType(CardType.LAND) && card.hasInsetSpell()) {
                    adventureLandIds.add(card.getId());
                }
                if (!card.hasType(CardType.LAND)) {
                    nonlandCardIds.add(card.getId());
                    if (offered) {
                        castableSpellIds.add(card.getId());
                    }
                    break;
                }
            }
        }

        if (exileEffect.opponentChoosesCard()) {
            if (nonlandCardIds.isEmpty()) {
                return;
            }
            chosenOpponentSupport.chooseThen(gameData, controllerId, sourceName,
                    new ChosenOpponentFollowUp.SetExiledCardAside(controllerId, nonlandCardIds,
                            exileEffect.maxCastCount(), adventureLandIds));
            return;
        }

        castableSpellIds.addAll(adventureLandIds);
        if (castableSpellIds.isEmpty()) {
            log.info("Game {} - {} found no castable spells among the exiled cards",
                    gameData.id, sourceName);
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.upTo(exileEffect.maxCastCount(), controllerId,
                        gameData.exiledCards(castableSpellIds), CardChoiceContext.CastWithoutPaying.PROMPT,
                        new CardChoiceContext.CastWithoutPaying()));
        log.info("Game {} - {} awaiting cast choices for {} exiled spells",
                gameData.id, sourceName, castableSpellIds.size());
    }

    @Override
    public Class<ChosenOpponentFollowUp.SetExiledCardAside> followUpType() {
        return ChosenOpponentFollowUp.SetExiledCardAside.class;
    }

    /** The opponent chooses the nonland card the controller may not cast; land cards can't be chosen. */
    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.SetExiledCardAside followUp) {
        if (opponentId == null) {
            return;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(opponentId,
                gameData.exiledCards(followUp.nonlandCardIds()),
                GameText.plain("Choose a nonland card exiled with Plargg and Nassari."),
                new CardChoiceContext.SetAsideThenCastOthers(followUp.controllerId(),
                        Stream.concat(followUp.nonlandCardIds().stream(), followUp.adventureLandIds().stream())
                                .toList(), followUp.maxCastCount())));
    }

    private static boolean isSpell(Card card) {
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
            return true;
        }
        return card.getType().isPermanentType() && !card.hasType(CardType.LAND);
    }
}
