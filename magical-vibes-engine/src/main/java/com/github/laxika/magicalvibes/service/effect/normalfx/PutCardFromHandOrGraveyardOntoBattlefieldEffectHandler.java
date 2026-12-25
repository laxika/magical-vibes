package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOrGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;

/**
 * "You may put a [filter] card from your hand or graveyard onto the battlefield": offers the matching cards of both
 * zones as one choice of up to one, then puts the chosen card onto the battlefield.
 */
@Component
@RequiredArgsConstructor
public class PutCardFromHandOrGraveyardOntoBattlefieldEffectHandler implements ChosenCardsEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCardFromHandOrGraveyardOntoBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var put = (PutCardFromHandOrGraveyardOntoBattlefieldEffect) effect;
        UUID playerId = entry.getControllerId();
        List<Card> choices = new ArrayList<>();
        addMatchingCards(choices, gameData.playerHands.get(playerId), Zone.HAND, put.predicate(),
                entry.getCard().getId(), gameData, playerId);
        addMatchingCards(choices, gameData.playerGraveyards.get(playerId), Zone.GRAVEYARD, put.predicate(),
                entry.getCard().getId(), gameData, playerId);
        if (choices.isEmpty()) {
            return;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, playerId, choices,
                GameText.plain("Choose up to one " + put.label()
                        + " card from your hand or graveyard to put onto the battlefield."),
                new CardChoiceContext.ForEffect(put)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        if (cards.isEmpty()) {
            return Epilogue.FINISH;
        }
        var put = (PutCardFromHandOrGraveyardOntoBattlefieldEffect) effect;
        UUID playerId = player.getId();
        Card chosen = cards.getFirst();
        String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        String zone = "hand";
        if (!gameData.playerHands.getOrDefault(playerId, List.of()).remove(chosen)) {
            gameData.playerGraveyards.get(playerId).remove(chosen);
            zone = "graveyard";
            graveyardService.notifyCardsLeftGraveyard(gameData, playerId, chosen);
        }

        Permanent permanent = new Permanent(chosen, "hand".equals(zone) ? Zone.HAND : Zone.GRAVEYARD);
        if (put.grantHaste()) {
            gameData.addEffectOnPermanent(sourceName, null, playerId,
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), permanent.getId(), Duration.PERMANENT);
        }
        EnterWithCountersEffect enterWithCounters = put.enterWithCounter() != null && put.enterWithCounterCount() > 0
                ? new EnterWithCountersEffect(put.enterWithCounter(), new Fixed(put.enterWithCounterCount()))
                : null;
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, permanent,
                battlefieldEntryService.snapshotEnterTappedTypes(gameData), List.of(), enterWithCounters);
        graveyardReturnSupport.handleCreatureEtbAndLegendRule(gameData, playerId, permanent, chosen);
        if (put.returnToHandAtEndStep()) {
            DelayedPermanentActions.scheduleForResolution(gameData, playerId, permanent,
                    new DelayedPermanentAction(permanent.getId(),
                            DelayedPermanentActionKind.RETURN_TO_HAND_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " puts "
                + chosen.getName() + " from their " + zone + " onto the battlefield ("
                + sourceName + ")."));
        return Epilogue.FINISH;
    }

    private void addMatchingCards(List<Card> destination, List<Card> cards, Zone origin, CardPredicate predicate,
                                    UUID sourceCardId, GameData gameData, UUID playerId) {
        if (cards == null) {
            return;
        }
        for (Card card : cards) {
            if (predicateEvaluationService.matchesCardPredicate(card, predicate, sourceCardId,
                    gameData, playerId)
                    && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, origin)) {
                destination.add(card);
            }
        }
    }
}
