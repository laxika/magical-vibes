package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffectHandler
        implements NormalEffectHandlerBean, GoesOnAfterCounters {

    private final GameQueryService gameQueryService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect kathrilEffect =
                (PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect) effect;
        List<CounterType> matchingCounterTypes = kathrilEffect.counterTypes().stream()
                .filter(counterType -> counterType.grantedKeyword() != null || counterType.hexproofFromColor() != null)
                .filter(counterType -> hasKeywordInControllerGraveyard(gameData, entry, counterType))
                .distinct()
                .toList();
        beginCounterPlacement(gameData, entry, matchingCounterTypes, 0);
    }

    /** Refuses an answer when no resolution waits for the creature choice. */
    public void checkChoice(GameData gameData) {
        if (gameData.pendingEffectResolutionEntry == null) {
            throw new IllegalStateException("No effect is waiting for a creature choice");
        }
    }

    /** Puts the counter on the chosen creature, an answer {@link #checkChoice} accepted, and asks the next one. */
    public void completeChoice(GameData gameData, UUID chosenPermanentId,
                               PermanentChoiceContext.KathrilKeywordCounterChoice context) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;

        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenPermanentId);
        UUID chosenController = gameQueryService.findPermanentController(gameData, chosenPermanentId);
        boolean legal = chosen != null && gameQueryService.isCreature(gameData, chosen)
                && entry.getControllerId().equals(chosenController);
        putCounterThenGoOn(gameData, entry, legal ? chosen : null, context.counterType(),
                context.remainingCounterTypes(), context.countersPlaced());
    }

    /** Puts a counter of {@code counterType} on {@code target}, if there is one, then goes on with the other kinds. */
    private void putCounterThenGoOn(GameData gameData, StackEntry entry, Permanent target, CounterType counterType,
                                    List<CounterType> remainingCounterTypes, int countersPlaced) {
        simultaneousCounterSupport.putThenGoOn(gameData, entry, target == null ? List.of()
                        : List.of(new ChoiceContext.PlannedCounters(target.getId(), counterType, 1,
                        entry.getControllerId())),
                new PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect(
                        remainingCounterTypes, countersPlaced));
    }

    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        var rest = (PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect) step.effect();
        beginCounterPlacement(gameData, entry, rest.counterTypes(), rest.countersPut() + step.total());
    }

    private void beginCounterPlacement(GameData gameData, StackEntry entry,
                                       List<CounterType> remainingCounterTypes, int countersPlaced) {
        if (remainingCounterTypes.isEmpty()) {
            putPlusOneCountersOnSource(gameData, entry, countersPlaced);
            return;
        }

        CounterType counterType = remainingCounterTypes.getFirst();
        List<UUID> creatureIds = controlledCreatureIds(gameData, entry.getControllerId());
        if (creatureIds.isEmpty()) {
            beginCounterPlacement(gameData, entry, remainingCounterTypes.subList(1,
                    remainingCounterTypes.size()), countersPlaced);
            return;
        }

        if (creatureIds.size() == 1) {
            Permanent target = gameQueryService.findPermanentById(gameData, creatureIds.getFirst());
            putCounterThenGoOn(gameData, entry, target, counterType, remainingCounterTypes.subList(1,
                    remainingCounterTypes.size()), countersPlaced);
            return;
        }

        List<CounterType> remainingAfterChoice = remainingCounterTypes.subList(1,
                remainingCounterTypes.size());
        PermanentChoiceContext.KathrilKeywordCounterChoice context =
                new PermanentChoiceContext.KathrilKeywordCounterChoice(
                        entry.getCard(), entry.getControllerId(), entry.getSourcePermanentId(),
                        counterType, remainingAfterChoice, countersPlaced);
        gameData.interaction.setPermanentChoiceContext(context);
        String counterName = permanentCounterSupport.counterTypeName(counterType);
        playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), creatureIds, context,
                "Choose a creature you control to receive a "
                        + counterName + " counter.");
    }

    private void putPlusOneCountersOnSource(GameData gameData, StackEntry entry, int countersPlaced) {
        if (countersPlaced <= 0 || entry.getSourcePermanentId() == null) {
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source != null) {
            simultaneousCounterSupport.putOn(
                    gameData, entry, source, CounterType.PLUS_ONE_PLUS_ONE, countersPlaced);
        }
    }

    private boolean hasKeywordInControllerGraveyard(GameData gameData, StackEntry entry,
                                                    CounterType counterType) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(entry.getControllerId(), List.of());
        if (counterType.hexproofFromColor() != null) {
            CardEffect hexproofFromColor = TargetingRestrictionEffect.hexproofFromColors(
                    Set.of(counterType.hexproofFromColor()));
            return graveyard.stream()
                    .filter(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData))
                    .anyMatch(card -> card.getStaticEffects().contains(hexproofFromColor));
        }
        return graveyard.stream()
                .filter(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData))
                .anyMatch(card -> card.getKeywords().contains(counterType.grantedKeyword()));
    }

    private List<UUID> controlledCreatureIds(GameData gameData, UUID controllerId) {
        return gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .map(Permanent::getId)
                .toList();
    }
}
