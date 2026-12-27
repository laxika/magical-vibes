package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TargetLibraryAction;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Resolves {@link LookAtTopCardsOfTargetLibraryEffect}: shows its looker the cards and leaves them where they are. What is
 * done with them is the entry's next steps; only Visions' "you may have that player shuffle" is asked here.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTopCardsOfTargetLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final CardRevealService cardRevealService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopCardsOfTargetLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopCardsOfTargetLibraryEffect e = (LookAtTopCardsOfTargetLibraryEffect) effect;
        UUID controllerId = entry.getControllerId();
        if (e.libraries() != null) {
            lookAtNamedLibraries(gameData, entry, e, controllerId);
            return;
        }
        if (entry.takeCardPicks(entry.getResolvingEffectIndex()) != null) {
            // The controller has closed the window that showed the card.
            return;
        }
        UUID targetPlayerId = entry.getTargetId() != null ? entry.getTargetId() : controllerId;
        List<Card> deck = gameData.playerDecks.getOrDefault(targetPlayerId, List.of());
        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        int requested = amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()));
        int actual = Math.min(requested, deck.size());
        if (actual == 0) {
            if (requested == 0) {
                return;
            }
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                    .text(": " + targetName + "'s library is empty.").build());
            if (e.action() == TargetLibraryAction.LOOK_ONLY) {
                cardRevealService.revealToPlayer(gameData, targetPlayerId, GameEventFact.RevealZone.LIBRARY,
                        List.of(), controllerId);
            } else {
                resolveMayShuffle(gameData, entry, controllerId, targetPlayerId, List.of(), 0, controllerName,
                        targetName);
            }
            return;
        }
        if (e.action() == TargetLibraryAction.MAY_SHUFFLE) {
            resolveMayShuffle(gameData, entry, controllerId, targetPlayerId, deck, actual, controllerName, targetName);
        } else {
            resolveLookOnly(gameData, entry, requested, controllerId, targetPlayerId,
                    List.copyOf(deck.subList(0, actual)), controllerName, targetName);
        }
    }

    /**
     * "Look at the top card of your library / of each player's library": its looker looks, privately, at the top
     * cards of each library {@code e.libraries()} names, in APNAP order. Nothing is asked and nothing moves; the log
     * names no card (CR 400.2). Records {@link StepKind#LOOK}: the looked-at cards, still in their libraries
     * (CR 701.20b, 701.20e). The search window the next step has the looker choose in shows them, so nothing pops up
     * then.
     */
    private void lookAtNamedLibraries(GameData gameData, StackEntry entry, LookAtTopCardsOfTargetLibraryEffect e,
                                      UUID controllerId) {
        UUID lookerId = e.looker() == null ? controllerId
                : subjectResolutionService.player(gameData, entry, e, e.looker());
        String lookerName = gameData.playerIdToName.get(lookerId);
        boolean shownByNextStep = nextStepShowsTheCards(entry);
        int requested = amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()));
        entry.recordStep(StepKind.LOOK, StepOutcome.NONE);
        if (requested <= 0) {
            return;
        }
        List<UUID> lookedIds = new ArrayList<>();
        List<UUID> ownerIds = new ArrayList<>();
        List<MovedCard> whereTheyAre = new ArrayList<>();
        for (UUID playerId : subjectResolutionService.players(gameData, entry, e, e.libraries())) {
            List<Card> deck = gameData.playerDecks.getOrDefault(playerId, List.of());
            String ownerName = gameData.playerIdToName.get(playerId);
            if (deck.isEmpty()) {
                gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                        .text(": " + ownerName + "'s library is empty.").build());
                continue;
            }
            int actual = Math.min(requested, deck.size());
            gameLogService.append(gameData, GameLog.text(lookerName + " looks at the top "
                    + (actual == 1 ? "card" : LibraryRevealSupport.pluralCards(actual)) + " of "
                    + (e.looker() != null && playerId.equals(lookerId) ? "their" : ownerName + "'s") + " library."));
            List<Card> looked = new ArrayList<>(deck.subList(0, actual));
            if (!shownByNextStep) {
                cardRevealService.revealToPlayer(gameData, playerId, GameEventFact.RevealZone.LIBRARY, looked,
                        lookerId);
            }
            ownerIds.add(playerId);
            for (Card card : looked) {
                lookedIds.add(card.getId());
                whereTheyAre.add(new MovedCard(card.getId(), card.getId(), Zone.LIBRARY, playerId));
            }
        }
        if (!lookedIds.isEmpty()) {
            entry.recordStep(StepKind.LOOK, StepOutcome.ofObjects(lookedIds, ownerIds, whereTheyAre));
        }
    }

    private static boolean nextStepShowsTheCards(StackEntry entry) {
        int next = entry.getResolvingEffectIndex() + 1;
        List<CardEffect> effects = entry.getEffectsToResolve();
        return next < effects.size() && effects.get(next) instanceof ChooseCardEffect choice
                && choice.pickedInSearchWindow();
    }

    /**
     * A single card (Dewdrop Spy) is shown in the search window, which the controller closes before the game goes on;
     * several (Orcish Spy) without waiting. Either way the library is left as it is.
     */
    private void resolveLookOnly(GameData gameData, StackEntry entry, int requested, UUID controllerId,
                                 UUID targetPlayerId, List<Card> topCards, String controllerName, String targetName) {
        gameLogService.append(gameData, GameLog.text(controllerName + " looks at the top "
                + (requested == 1 ? "card" : LibraryRevealSupport.pluralCards(topCards.size())) + " of " + targetName
                + "'s library."));
        if (requested != 1) {
            cardRevealService.revealToPlayer(gameData, targetPlayerId, GameEventFact.RevealZone.LIBRARY, topCards,
                    controllerId);
            return;
        }
        String prompt = "The top card of " + targetName + "'s library. It will remain on top.";
        entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex(), 0, List.of()));
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.choosing(controllerId, targetPlayerId, topCards, topCards, true, prompt),
                prompt, true));
    }

    private void resolveMayShuffle(GameData gameData, StackEntry entry, UUID controllerId,
            UUID targetPlayerId, List<Card> deck, int actual, String controllerName, String targetName) {
        String sourceName = entry.getCard().getName();
        String names = deck.subList(0, actual).stream().map(Card::getName).collect(Collectors.joining(", "));
        gameLogService.append(gameData, GameLog.text(
                controllerName + " looks at the top " + LibraryRevealSupport.pluralCards(actual) + " of " + targetName + "'s library."));
        log.info("Game {} - {} looks at top {} of {}'s library ({})", gameData.id, controllerName, actual, targetName, sourceName);
        GameText prompt = GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                .text(" — Top " + LibraryRevealSupport.pluralCards(actual) + " of " + targetName + "'s library: "
                        + names + ". Have that player shuffle their library?").build();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                entry.getCard(),
                controllerId,
                List.of(new ShuffleLibraryEffect(true)),
                prompt,
                targetPlayerId));
    }
}
