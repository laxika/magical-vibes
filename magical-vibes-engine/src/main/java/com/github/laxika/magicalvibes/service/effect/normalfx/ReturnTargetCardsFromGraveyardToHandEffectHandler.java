package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ReturnTargetCardsFromGraveyardToHandEffectHandler implements NormalEffectHandlerBean {

    private final GraveyardReturnSupport graveyardReturnSupport;
    private final UnlessPaysEffectHandler unlessPaysEffectHandler;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;

    public ReturnTargetCardsFromGraveyardToHandEffectHandler(GraveyardReturnSupport graveyardReturnSupport) {
        this(graveyardReturnSupport, null, null, null);
    }

    public ReturnTargetCardsFromGraveyardToHandEffectHandler(
            GraveyardReturnSupport graveyardReturnSupport,
            UnlessPaysEffectHandler unlessPaysEffectHandler) {
        this(graveyardReturnSupport, unlessPaysEffectHandler, null, null);
    }

    @Autowired
    public ReturnTargetCardsFromGraveyardToHandEffectHandler(
            GraveyardReturnSupport graveyardReturnSupport,
            @org.springframework.context.annotation.Lazy UnlessPaysEffectHandler unlessPaysEffectHandler,
            InteractionHandlerRegistry interactionHandlerRegistry,
            PredicateEvaluationService predicateEvaluationService) {
        this.graveyardReturnSupport = graveyardReturnSupport;
        this.unlessPaysEffectHandler = unlessPaysEffectHandler;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnTargetCardsFromGraveyardToHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ReturnTargetCardsFromGraveyardToHandEffect) effect;
        if (e.unlessAnyPlayerPaysX()) {
            // "… unless any player pays {X}" (CR 118.12a): every player is asked in turn, even after one paid
            // (CR 101.4; Soul Strings' ruling); the return waits on the answers.
            int effectIndex = entry.getEffectsToResolve().indexOf(effect);
            if (effectIndex >= 0 && unlessPaysEffectHandler != null) {
                UnlessPaysEffect unless = new UnlessPaysEffect(Subjects.eachPlayer(), PayManaCost.x(),
                        e.withoutAnyPlayerPaysX(), null)
                        .withPrompt("Pay {" + entry.getXValue() + "} to prevent "
                                + FaceDownVisibility.ref(gameData, entry).renderPublic() + "'s effect?");
                entry.replaceEffectToResolve(effectIndex, unless);
                switch (unlessPaysEffectHandler.nextStep(gameData, entry, unless, effectIndex)) {
                    case ASK -> unlessPaysEffectHandler.resolve(gameData, entry, unless);
                    case NOT_PAID -> resolve(gameData, entry, e.withoutAnyPlayerPaysX());
                    default -> {
                    }
                }
                return;
            }
        }

        if (e.opponentChoosesOneForHand()) {
            resolveOpponentChoice(gameData, entry, e);
            return;
        }

        if (e.bargainedBattlefieldMaxManaValue() != null && entry.isKicked()) {
            CardPicks chosen = entry.takeCardPicks(entry.getResolvingEffectIndex());
            if (chosen != null) {
                returnToHandOrBattlefield(gameData, entry, e, chosen.answer());
                return;
            }
            List<Card> eligibleCards = entry.getTargetCardIdsForEffect(e).stream()
                    .map(cardId -> gameData.playerGraveyards
                            .getOrDefault(entry.getControllerId(), List.of()).stream()
                            .filter(card -> card.getId().equals(cardId))
                            .findFirst()
                            .orElse(null))
                    .filter(card -> card != null
                            && (e.filter() == null || predicateEvaluationService.matchesCardPredicate(
                            card, e.filter(), entry.getSourceObjectCardId(), gameData, entry.getControllerId()))
                            && gameData.manaValueOf(card) <= e.bargainedBattlefieldMaxManaValue()
                            // A card that can't enter can't be the one put onto the battlefield (CR 608.2d).
                            && !graveyardReturnSupport.isCardBlockedFromEnteringFromZone(
                            gameData, card, Zone.GRAVEYARD))
                    .toList();
            if (!eligibleCards.isEmpty()) {
                entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex()));
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.MultiGraveyardChoice(
                        entry.getControllerId(), eligibleCards, 1,
                        "Choose up to one of those cards to put onto the battlefield instead of returning it to hand."));
                return;
            }
        }

        int returnedCount = graveyardReturnSupport.processTargetedGraveyardCards(gameData, entry,
                entry.getTargetCardIdsForEffect(effect),
                (graveyard, card) -> {
                    UUID graveyardOwnerId = findGraveyardOwner(gameData, graveyard, card);
                    UUID handOwnerId = e.returnToOwnersHand()
                            ? graveyardOwnerId
                            : entry.getControllerId();
                    graveyardReturnSupport.addCardToHandFromGraveyard(
                            gameData, graveyardOwnerId, handOwnerId, card);
                },
                " returns ", " from graveyard to hand.");
        if (e.recordsReturnedCount()) {
            entry.setEventValue(returnedCount);
        }
    }

    /** The targets return together: those of {@code battlefieldIds} to the battlefield, the others to their owner's hand. */
    private void returnToHandOrBattlefield(GameData gameData, StackEntry entry,
                                           ReturnTargetCardsFromGraveyardToHandEffect effect, List<UUID> battlefieldIds) {
        UUID controllerId = entry.getControllerId();
        graveyardReturnSupport.processTargetedGraveyardTargets(gameData, entry, entry.getTargetCardIdsForEffect(effect),
                (graveyard, card) -> {
                    if (battlefieldIds.contains(card.getId())) {
                        graveyardReturnSupport.putCardOntoBattlefield(gameData, controllerId, card);
                    } else {
                        graveyardReturnSupport.addCardToHandFromGraveyard(gameData, controllerId, controllerId, card);
                    }
                },
                " returns ", " from graveyard.");
    }

    private void resolveOpponentChoice(GameData gameData, StackEntry entry,
                                       ReturnTargetCardsFromGraveyardToHandEffect effect) {
        List<Card> legalTargets = legalTargets(gameData, entry, effect);
        GraveyardTargetOperationState state = gameData.graveyardTargetOperation;
        UUID chosenCardId = state.wakeToSlaughterChosenCardId;
        state.wakeToSlaughterChosenCardId = null;

        if (chosenCardId != null) {
            gameData.rerunCurrentEffectAfterInteraction = false;
            Card chosen = legalTargets.stream()
                    .filter(card -> card.getId().equals(chosenCardId))
                    .findFirst()
                    .orElse(null);
            if (chosen != null) {
                applyOpponentChoice(gameData, entry, effect, legalTargets, chosen);
            }
            return;
        }

        if (legalTargets.isEmpty()) {
            return;
        }

        if (legalTargets.size() == 1) {
            applyOpponentChoice(gameData, entry, effect, legalTargets, legalTargets.getFirst());
            return;
        }
        // "An opponent chooses one of them": the caster chooses that opponent as the spell resolves (CR 608.2d), the
        // choice put before this effect, which then reads it.
        List<UUID> chosenOpponents = entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds();
        UUID opponentId;
        if (!chosenOpponents.isEmpty()) {
            opponentId = chosenOpponents.getFirst();
        } else if (ChoosePlayerEffectHandler.opponentToBeChosenFirst(gameData, entry, effect)) {
            return;
        } else {
            opponentId = ChoosePlayerEffectHandler.onlyOpponent(gameData, entry.getControllerId());
        }
        if (opponentId == null || !gameData.playerIds.contains(opponentId)) {
            applyOpponentChoice(gameData, entry, effect, legalTargets, legalTargets.getFirst());
            return;
        }

        state.resolutionTimeWakeToSlaughterResume = true;
        gameData.rerunCurrentEffectAfterInteraction = true;
        List<Integer> indices = IntStream.range(0, legalTargets.size()).boxed().toList();
        interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                .builder(opponentId, indices, GraveyardChoiceDestination.MAY_ABILITY_TARGET,
                        entry.getCard().getName()
                                + " — choose a creature card to return to its owner's hand."
                                + " The other returns to the battlefield under your control with haste.")
                .cardPool(new ArrayList<>(legalTargets))
                .mandatory(true)
                .build());
    }

    private List<Card> legalTargets(GameData gameData, StackEntry entry,
                                    ReturnTargetCardsFromGraveyardToHandEffect effect) {
        List<Card> graveyard = gameData.playerGraveyards.get(entry.getControllerId());
        if (graveyard == null || graveyard.isEmpty()) {
            return List.of();
        }
        return entry.getTargetCardIdsForEffect(effect).stream()
                .map(cardId -> graveyard.stream()
                        .filter(card -> card.getId().equals(cardId))
                        .findFirst()
                        .orElse(null))
                .filter(card -> card != null
                        && (effect.filter() == null || predicateEvaluationService.matchesCardPredicate(
                        card, effect.filter(), entry.getSourceObjectCardId(), gameData, entry.getControllerId())))
                .toList();
    }

    private void applyOpponentChoice(GameData gameData, StackEntry entry,
                                      ReturnTargetCardsFromGraveyardToHandEffect effect,
                                      List<Card> legalTargets, Card handCard) {
        graveyardReturnSupport.processTargetedGraveyardTargets(gameData, entry,
                List.of(handCard.getId()),
                (graveyard, card) -> graveyardReturnSupport.addCardToHandFromGraveyard(
                        gameData, entry.getControllerId(), entry.getControllerId(), card),
                " returns ", " from graveyard to hand.");

        legalTargets.stream()
                .filter(card -> !card.getId().equals(handCard.getId()))
                .findFirst()
                .ifPresent(card -> graveyardReturnSupport.resolvePreTargetedById(
                        gameData,
                        entry,
                        ReturnCardFromGraveyardEffect.builder()
                                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                                .filter(effect.filter())
                                .grantHaste(true)
                                .exileAtEndStep(true)
                                .build(),
                        entry.getControllerId(),
                        entry.getSourceObjectCardId(),
                        card.getId()));
    }

    private UUID findGraveyardOwner(GameData gameData, java.util.List<com.github.laxika.magicalvibes.model.Card> graveyard,
                                     com.github.laxika.magicalvibes.model.Card card) {
        if (card.getOwnerId() != null) {
            return card.getOwnerId();
        }
        return gameData.playerGraveyards.entrySet().stream()
                .filter(entry -> entry.getValue() == graveyard)
                 .map(java.util.Map.Entry::getKey)
                 .findFirst()
                 .orElseThrow(() -> new IllegalStateException("Returned card has no graveyard owner"));
    }
}
