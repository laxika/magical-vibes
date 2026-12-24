package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect.Replacement;
import com.github.laxika.magicalvibes.model.effect.RevealUntilCardPredicateRestOnBottomRandomEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves Chaotic Transformation. The controller, name and card types of every target are recorded before the
 * targets are exiled as one event, so each replacement reads them as the permanent last existed. The replacements
 * are then made one at a time, starting with the active player's: a controller with several chooses which is next,
 * and the rest is inserted as the next step of the same stack entry, so one reveal, with its battlefield entry and
 * shuffle and any choices they ask for, is complete before the next reveal begins.
 */
@Component
@RequiredArgsConstructor
public class ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final RevealUntilCardPredicateRestOnBottomRandomEffectHandler revealHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var typed = (ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect) effect;
        List<Replacement> remaining = typed.remaining() == null
                ? exileTargets(gameData, entry, effect) : new ArrayList<>(typed.remaining());
        if (remaining.isEmpty()) return;

        int index = entry.getResolvingEffectIndex();
        UUID controllerId = remaining.getFirst().controllerId();
        List<Replacement> options = remaining.stream()
                .filter(item -> item.controllerId().equals(controllerId)).toList();
        if (typed.selectedPermanentId() == null && options.size() > 1) {
            entry.replaceEffectToResolve(index,
                    new ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect(remaining, null));
            List<String> labels = IntStream.range(0, options.size())
                    .mapToObj(i -> (i + 1) + ": " + options.get(i).name()).toList();
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    controllerId, null, null,
                    new ChoiceContext.PermanentReplacementOrder(
                            options.stream().map(Replacement::permanentId).toList()),
                    labels, "Choose the next permanent to replace."));
            gameData.rerunCurrentEffectAfterInteraction = true;
            return;
        }

        Replacement next = typed.selectedPermanentId() == null ? options.getFirst()
                : options.stream().filter(item -> item.permanentId().equals(typed.selectedPermanentId()))
                .findFirst().orElseThrow();
        remaining.remove(next);
        if (!remaining.isEmpty()) {
            entry.insertEffectsToResolve(index + 1, List.of(
                    new ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect(remaining, null)));
        }
        StackEntry revealEntry = new StackEntry(entry);
        revealEntry.setControllerId(next.controllerId());
        List<CardPredicate> predicates = next.cardTypes().stream()
                .map(type -> (CardPredicate) new CardTypePredicate(type)).toList();
        revealHandler.resolve(gameData, revealEntry,
                new RevealUntilCardPredicateRestOnBottomRandomEffect(
                        new CardAnyOfPredicate(predicates), LibrarySearchDestination.BATTLEFIELD), true);
    }

    private List<Replacement> exileTargets(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> targetIds = entry.targetsForEffect(effect);
        List<Permanent> targets = new ArrayList<>();
        List<Replacement> snapshots = new ArrayList<>();
        for (UUID targetId : new LinkedHashSet<>(targetIds)) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (target == null || controllerId == null) continue;
            targets.add(target);
            snapshots.add(new Replacement(targetId, controllerId,
                    gameQueryService.getEffectiveName(gameData, target),
                    gameQueryService.getEffectiveCardTypes(gameData, target)));
        }
        List<Replacement> exiled = new ArrayList<>();
        departureService.departNow(gameData, DepartureBatch.moving(targets, Destination.exile()),
                DepartureService.Hooks.afterEach((intent, target, snapshot, leftFor) -> {
                    if (leftFor == Zone.EXILE) {
                        snapshots.stream().filter(replacement -> replacement.permanentId().equals(target.getId()))
                                .forEach(exiled::add);
                        gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " is exiled."));
                    }
                }));
        permanentRemovalService.removeOrphanedAuras(gameData);
        List<UUID> playerOrder = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = playerOrder.indexOf(gameData.activePlayerId);
        if (activeIndex >= 0) java.util.Collections.rotate(playerOrder, -activeIndex);
        exiled.sort(Comparator.comparingInt(item -> playerOrder.indexOf(item.controllerId())));
        return exiled;
    }
}
