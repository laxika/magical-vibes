package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.EmptyLibraryDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnFromGraveyardInsteadOfDrawEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.DredgeSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** A card comes back from the graveyard instead: Forbidden Crypt, Out of the Tombs and dredge. */
@Component
@Order(5)
class GraveyardDrawReplacements extends DrawCandidateSource {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final DredgeSupport dredgeSupport;

    GraveyardDrawReplacements(GameQueryService gameQueryService, GameLogService gameLogService,
                              @Lazy GameOutcomeService gameOutcomeService,
                              @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                              @Lazy DredgeSupport dredgeSupport) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.gameOutcomeService = gameOutcomeService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.dredgeSupport = dredgeSupport;
    }

    @Override
    protected void collect(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        UUID playerId = draw.playerId();
        if (gameData.playerDecks.getOrDefault(playerId, List.of()).isEmpty()) {
            addFirst(gameData, draw, "EmptyLibraryReturn",
                    gameQueryService.staticAbilitiesInForce().controlledBy(gameData, playerId,
                        EmptyLibraryDrawReplacementEffect.class),
                    into, (source, replaced) -> returnOrLose(gameData, playerId,
                            card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData)
                                    && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card,
                                            Zone.GRAVEYARD),
                            GraveyardChoiceDestination.BATTLEFIELD,
                            "Return a creature card from your graveyard to the battlefield.",
                            " can't return a creature card from their graveyard and loses the game."));
        }
        addFirst(gameData, draw, "GraveyardReturn",
                gameQueryService.staticAbilitiesInForce().controlledBy(gameData, playerId,
                        ReturnFromGraveyardInsteadOfDrawEffect.class),
                into, (source, replaced) -> returnOrLose(gameData, playerId, card -> true,
                        GraveyardChoiceDestination.HAND, "Return a card from your graveyard to your hand.",
                        " can't return a card from their graveyard and loses the game."));
        for (Card card : dredgeSupport.dredgeCards(gameData, draw)) {
            into.add(new DrawReplacement(DredgeSupport.key(card), GameText.builder()
                    .text("Dredge " + dredgeSupport.dredgeCount(gameData, card) + " \u2014 ")
                    .ref(GameText.ObjectRef.visible(card)).build(),
                    replaced -> dredgeSupport.dredge(gameData, playerId, card)));
        }
    }

    /** "Return a [card] from your graveyard ... instead. If you can't, you lose the game." */
    private void returnOrLose(GameData gameData, UUID playerId, Predicate<Card> returnable,
                              GraveyardChoiceDestination destination, String prompt, String lossLog) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<Integer> indices = IntStream.range(0, graveyard.size())
                .filter(index -> returnable.test(graveyard.get(index)))
                .boxed()
                .toList();
        if (!indices.isEmpty()) {
            interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                    .builder(playerId, indices, destination, prompt)
                    .mandatory(true)
                    .build());
        } else if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EFFECT) == LossOutcome.LOSES) {
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + lossLog));
            gameOutcomeService.declareWinner(gameData, gameQueryService.getOpponentId(gameData, playerId));
        }
    }
}
