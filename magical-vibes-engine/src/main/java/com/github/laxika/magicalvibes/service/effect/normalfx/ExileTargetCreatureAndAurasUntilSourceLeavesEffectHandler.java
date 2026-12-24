package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PendingExileReturns;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreatureAndAurasUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves the source-linked exile used by Tawnos's Coffin, and creates its delayed "when this artifact leaves the
 * battlefield or becomes untapped, return that exiled card" ability: one delayed
 * triggered ability about the source, for this resolution's creature and Auras, whose effects are
 * {@link PutCardsOntoBattlefieldEffect} over the exiled cards.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTargetCreatureAndAurasUntilSourceLeavesEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetCreatureAndAurasUntilSourceLeavesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        Permanent target = entry.getTargetId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (target == null || !gameQueryService.isCreature(gameData, target)) {
            return;
        }

        boolean targetIsToken = target.getCard().isToken();
        Map<CounterType, Integer> counters = new EnumMap<>(target.getCounters());
        List<Card> targetCards = target.cardsLeavingBattlefield();
        if (targetCards.isEmpty()) {
            return;
        }

        List<Card> additionalCards = new ArrayList<>(targetCards.subList(1, targetCards.size()));
        Set<UUID> cardsToAttach = new LinkedHashSet<>();
        List<Permanent> attachedAuras = attachedAuras(gameData, target.getId());
        List<Permanent> leaving = new ArrayList<>(attachedAuras);
        leaving.add(target);
        AtomicBoolean targetExiled = new AtomicBoolean();
        departureService.departNow(gameData, DepartureBatch.moving(leaving,
                        Destination.exiledWith(targetIsToken ? null : sourcePermanentId)),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor != Zone.EXILE) {
                        return;
                    }
                    if (permanent == target) {
                        targetExiled.set(true);
                        return;
                    }
                    List<Card> auraCards = permanent.cardsLeavingBattlefield();
                    additionalCards.addAll(auraCards);
                    if (!targetIsToken) {
                        auraCards.stream().map(Card::getId).forEach(cardsToAttach::add);
                    }
                }));
        if (!targetExiled.get()) {
            return;
        }

        // "When this artifact leaves the battlefield or becomes untapped, return that exiled card": a delayed
        // triggered ability of this resolution (CR 603.7a), controlled by the ability's controller (CR 603.7e), about
        // the exiled cards in the exile they are in now (CR 603.7c, 400.7). A source that left before the ability
        // resolved can no longer leave or untap, so none is made.
        if (!targetIsToken && sourcePermanentId != null
                && gameQueryService.findPermanentById(gameData, sourcePermanentId) != null) {
            List<Card> exiledCards = new ArrayList<>(targetCards);
            exiledCards.addAll(additionalCards);
            ResolutionResults exiled = PendingExileReturns.exiledNow(gameData, exiledCards);
            if (exiled != null) {
                gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.about(
                        entry.getControllerId(), entry.getCard(),
                        new TriggeredAbility(List.of(new TriggerCondition(Triggers.leavesBattlefield(ObjectRelation.THIS)),
                                new TriggerCondition(Triggers.becomesUntapped())), TriggerOptions.DEFAULT,
                                returnEffects(targetCards, cardsToAttach, counters).stream()
                                        .map(EffectRegistration::new).toList()),
                        sourcePermanentId, sourcePermanentId, false)
                        .withReferents(DelayedReferents.cards(exiled.outcome(StepKind.EXILE).objectIds())
                                .withStepResults(exiled)));
            }
        }

        permanentRemovalService.removeOrphanedAuras(gameData);
        gameLogService.append(gameData,
                GameLog.cardTextCard(targetCards.getFirst(), " is exiled by ", entry.getCard(), "."));
        log.info("Game {} - {} exiles {} and its attached Auras",
                gameData.id, entry.getCard().getName(), targetCards.getFirst().getName());
    }

    /**
     * "Return that exiled card to the battlefield under its owner's control tapped with the noted number and kind of
     * counters on it. If you do, return the other exiled cards to the battlefield under their owner's control attached
     * to that permanent": an Aura that can't enchant it, or one whose creature didn't return, stays exiled (CR 303.4g).
     */
    private static List<CardEffect> returnEffects(List<Card> creatureCards, Set<UUID> auraIds,
                                                  Map<CounterType, Integer> counters) {
        Set<UUID> creatureIds = new LinkedHashSet<>();
        creatureCards.forEach(card -> creatureIds.add(card.getId()));
        PutCardsOntoBattlefieldEffect returnPrimary = new PutCardsOntoBattlefieldEffect(
                Subjects.cardsThisWay(StepKind.EXILE, new CardIdSetPredicate(creatureIds)))
                .enteringTapped();
        for (Map.Entry<CounterType, Integer> noted : counters.entrySet()) {
            if (noted.getValue() > 0) {
                returnPrimary = returnPrimary.withEntryCounter(noted.getKey(), noted.getValue(), null);
            }
        }
        if (auraIds.isEmpty()) {
            return List.of(returnPrimary);
        }
        return List.of(returnPrimary, new PutCardsOntoBattlefieldEffect(
                Subjects.cardsThisWay(StepKind.EXILE, new CardIdSetPredicate(auraIds)))
                .attachedTo(Subjects.returnedThisResolution()));
    }

    private List<Permanent> attachedAuras(GameData gameData, UUID targetId) {
        List<Permanent> result = new ArrayList<>();
        gameData.forEachPermanent((ignored, permanent) -> {
            if (targetId.equals(permanent.getAttachedTo()) && permanent.getCard().isAura()) {
                result.add(permanent);
            }
        });
        return result;
    }

}
