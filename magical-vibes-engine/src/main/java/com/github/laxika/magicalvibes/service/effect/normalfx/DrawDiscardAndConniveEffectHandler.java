package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawBeforeConniveReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect.Part;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DrawDiscardAndConniveEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCounters {

    /** "Each nonland card discarded this way": one put into the library unrevealed isn't known to be one (CR 701.9c). */
    private static final DynamicAmount NONLAND_DISCARDED =
            AmountThisWay.discardedCards(new CardNotPredicate(new CardTypePredicate(CardType.LAND)));

    private final PlayerInteractionSupport playerInteractionSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final PlayerInputService playerInputService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DrawDiscardAndConniveEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DrawDiscardAndConniveEffect) effect;
        if (e.part() == Part.COUNTERS) {
            putCounters(gameData, entry, e);
            return;
        }
        PermanentSubject subject = e.subject();
        List<UUID> conniverIds = subjectResolutionService.permanentIds(gameData, entry, effect, subject);
        if (subject.declaresTarget()) {
            // An illegal target is not affected (CR 608.2b).
            conniverIds = conniverIds.stream()
                    .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                    .toList();
        }
        if (conniverIds.size() > 1) {
            conniveOneAtATime(gameData, entry, e, conniverIds);
            return;
        }
        UUID conniverId = conniverIds.isEmpty() ? null : conniverIds.getFirst();
        if (conniverId == null && !(subject instanceof PermanentSubject.Source)
                && !(subject instanceof PermanentSubject.Triggering)) {
            return;
        }
        connive(gameData, entry, e, conniverId);
    }

    /**
     * Several permanents connive one at a time (CR 701.50c): the first player in APNAP order who controls, or last
     * controlled, one of them chooses which connives next; the rest connive after it, in the same way.
     */
    private void conniveOneAtATime(GameData gameData, StackEntry entry, DrawDiscardAndConniveEffect connive,
                                   List<UUID> conniverIds) {
        for (UUID playerId : subjectResolutionService.players(gameData, entry, connive, Subjects.eachPlayer())) {
            List<UUID> theirs = conniverIds.stream()
                    .filter(id -> playerId.equals(connivingPlayerId(gameData, entry, connive, id)))
                    .toList();
            if (theirs.isEmpty()) {
                continue;
            }
            List<UUID> live = theirs.stream()
                    .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                    .toList();
            if (live.size() > 1) {
                playerInputService.beginRulePermanentChoice(gameData, playerId, live,
                        new PermanentChoiceContext.ConniveOrderChoice(entry, List.copyOf(conniverIds),
                                connive.amount()),
                        "Choose the next creature to connive.");
                return;
            }
            conniveNextThenTheRest(entry, connive.amount(), conniverIds,
                    live.isEmpty() ? theirs.getFirst() : live.getFirst());
            return;
        }
    }

    /** The chosen permanent connives first, then the rest one at a time. */
    public void completeOrderChoice(GameData gameData, UUID chosenId, PermanentChoiceContext.ConniveOrderChoice choice) {
        conniveNextThenTheRest(choice.resolvingEntry(), choice.amount(), choice.conniverIds(), chosenId);
    }

    private static void conniveNextThenTheRest(StackEntry entry, DynamicAmount amount, List<UUID> conniverIds,
                                               UUID nextId) {
        List<CardEffect> steps = new ArrayList<>();
        steps.add(new DrawDiscardAndConniveEffect(amount, Subjects.named(nextId)));
        List<PermanentSubject> rest = conniverIds.stream()
                .filter(id -> !id.equals(nextId))
                .<PermanentSubject>map(Subjects::named)
                .toList();
        if (rest.size() == 1) {
            steps.add(new DrawDiscardAndConniveEffect(amount, rest.getFirst()));
        } else if (rest.size() > 1) {
            steps.add(new DrawDiscardAndConniveEffect(amount, Subjects.allOf(rest.toArray(PermanentSubject[]::new))));
        }
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
    }

    /**
     * One permanent's connive, an instruction at a time (CR 608.2c): what follows a draw is a later step of the
     * resolution, so it waits for the choices the draw asks for, such as dredge.
     */
    private void connive(GameData gameData, StackEntry entry, DrawDiscardAndConniveEffect e, UUID sourcePermanentId) {
        UUID controllerId = connivingPlayerId(gameData, entry, e, sourcePermanentId);
        PermanentSubject conniver = sourcePermanentId == null ? e.subject() : Subjects.named(sourcePermanentId);

        Permanent source = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        int amount = Math.max(0, amountEvaluationService.evaluate(gameData, e.amount(),
                AmountContext.forStackEntry(entry, source)));
        if (amount == 0) {
            // A permanent that would connive 0 doesn't connive (CR 701.50e).
            return;
        }
        if (e.part() == Part.WHOLE) {
            int replacementDraws = gameQueryService.countPlayerControlledStaticEffects(
                    gameData, controllerId, DrawBeforeConniveReplacementEffect.class);
            if (replacementDraws > 0) {
                continueWith(entry, new DrawDiscardAndConniveEffect(new Fixed(amount), conniver, Part.DRAWS));
                playerInteractionSupport.applyDrawCards(gameData, controllerId, replacementDraws);
                return;
            }
        }
        if (e.part() != Part.DISCARDS) {
            continueWith(entry, new DrawDiscardAndConniveEffect(new Fixed(amount), conniver, Part.DISCARDS));
            playerInteractionSupport.applyDrawCards(gameData, controllerId, amount);
            return;
        }

        continueWith(entry, new DrawDiscardAndConniveEffect(e.amount(), conniver, Part.COUNTERS));
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        List<Card> hand = gameData.playerHands.get(controllerId);
        gameData.discardCausedByOpponent = false;
        playerInteractionSupport.resolveDiscardCards(gameData, controllerId,
                Math.min(amount, hand == null ? 0 : hand.size()));
    }

    /**
     * Puts a +1/+1 counter on the conniving permanent for each nonland card discarded, all at once (CR 701.50d); then
     * it has connived. One no longer on the battlefield connives using its last known information (CR 701.50b).
     */
    private void putCounters(GameData gameData, StackEntry entry, DrawDiscardAndConniveEffect e) {
        List<UUID> conniver = subjectResolutionService.permanentIds(gameData, entry, e, e.subject());
        if (conniver.isEmpty()) {
            return;
        }
        UUID conniverId = conniver.getFirst();
        Permanent live = gameQueryService.findPermanentById(gameData, conniverId);
        if (live != null) {
            int nonland = amountEvaluationService.evaluate(gameData, NONLAND_DISCARDED,
                    AmountContext.forStackEntry(entry, live));
            simultaneousCounterSupport.putThenGoOn(gameData, entry, List.of(new ChoiceContext.PlannedCounters(
                    live.getId(), CounterType.PLUS_ONE_PLUS_ONE, nonland,
                    gameQueryService.findPermanentController(gameData, live.getId()))), e);
            return;
        }
        Permanent lastKnown = isPermanent(entry.getSourcePermanentSnapshot(), conniverId)
                ? entry.getSourcePermanentSnapshot() : entry.getTriggeringPermanentSnapshot();
        if (isPermanent(lastKnown, conniverId)) {
            ActionEvents.connived(gameData, lastKnown, connivingPlayerId(gameData, entry, e, conniverId));
        }
    }

    private static boolean isPermanent(Permanent snapshot, UUID permanentId) {
        return snapshot != null && snapshot.getId().equals(permanentId);
    }

    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        PermanentSubject conniver = ((DrawDiscardAndConniveEffect) step.effect()).subject();
        subjectResolutionService.permanents(gameData, entry, step.effect(), conniver)
                .forEach(permanent -> ActionEvents.connived(gameData, permanent));
    }

    private static void continueWith(StackEntry entry, DrawDiscardAndConniveEffect rest) {
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(rest));
    }

    /**
     * Determines who draws and discards for a connive: the conniving permanent's controller at resolution
     * (CR 701.50a), or the player who last controlled it if it is no longer on the battlefield (CR 701.50b).
     */
    private UUID connivingPlayerId(GameData gameData, StackEntry entry, DrawDiscardAndConniveEffect connive,
                                   UUID sourcePermanentId) {
        return subjectResolutionService.controllerNowOrLast(gameData, entry, connive, sourcePermanentId);
    }
}
