package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import java.util.function.Consumer;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayersLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Handler for {@link ReturnToHandEffect}. The permanents are the effect's subject, found by
 * {@link SubjectResolutionService} and leave as one event; the targets or the triggering permanent with the optional
 * controller rider (Vapor Snag's life loss, Call to Heel's draw) and the last-known card recorded, the source as
 * itself. The subjectless
 * {@link ReturnToHandEffect#selfSpell()} returns the resolving spell, a target suspended card returns from exile, and a
 * target spell leaves the stack for its owner's hand. Every card that went to a hand is the RETURN step's.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnToHandEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final BounceSupport bounceSupport;
    private final PlayerInteractionSupport playerInteractionSupport;
    private final LifeSupport lifeSupport;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnToHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Map<UUID, Permanent> before = new LinkedHashMap<>();
        gameData.forEachPermanent((playerId, permanent) -> before.put(permanent.getId(), permanent));
        ReturnToHandEffect returning = (ReturnToHandEffect) effect;
        // What each was as it left, and the cards it was, for "that creature's power" and a perpetual rider.
        Map<UUID, LastKnownCardStats> known = new HashMap<>();
        Map<UUID, List<Card>> leaving = new HashMap<>();
        List<StepOutcome> spells = new ArrayList<>();
        returnToHand(gameData, entry, returning, permanent -> {
            known.put(permanent.getId(), ReturnStepSupport.lastKnown(gameData, gameQueryService, permanent));
            leaving.put(permanent.getId(), List.copyOf(permanent.cardsLeavingBattlefield()));
        }, spells::add);
        recordReturned(gameData, entry, before, known, leaving, spells);
    }

    /**
     * The step's result: the permanents that were on the battlefield before it and whose card is now in a hand (by
     * their id as the step acted on them), and the players whose hand each went to, its owner. A permanent a
     * replacement exiled instead was not returned. A target spell returned is added after them ({@code spells}).
     */
    private void recordReturned(GameData gameData, StackEntry entry, Map<UUID, Permanent> before,
                                Map<UUID, LastKnownCardStats> known, Map<UUID, List<Card>> leaving,
                                List<StepOutcome> spells) {
        Map<UUID, UUID> handOwners = new HashMap<>();
        gameData.playerHands.forEach((playerId, hand) -> hand.forEach(card -> handOwners.put(card.getId(), playerId)));
        List<UUID> returned = new ArrayList<>();
        List<UUID> owners = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        List<LastKnownCardStats> lastKnown = new ArrayList<>();
        before.forEach((permanentId, permanent) -> {
            // A melded permanent puts its two cards into the hand (CR 713.8), neither of them the card it showed.
            UUID ownerId = handOwners.get(permanent.getOriginalCard().getId());
            if (ownerId == null) {
                ownerId = leaving.getOrDefault(permanentId, List.of()).stream()
                        .map(card -> handOwners.get(card.getId()))
                        .filter(java.util.Objects::nonNull)
                        .findFirst().orElse(null);
            }
            if (ownerId != null && gameQueryService.findPermanentById(gameData, permanentId) == null) {
                returned.add(permanentId);
                owners.add(ownerId);
                if (known.containsKey(permanentId)) {
                    StepOutcome left = ReturnStepSupport.returned(gameData, permanent, leaving.get(permanentId),
                            known.get(permanentId));
                    moved.addAll(left.movedCards());
                    lastKnown.addAll(left.lastKnownPermanents());
                }
            }
        });
        StepOutcome outcome = StepOutcome.ofObjects(returned, owners, moved).withLastKnownPermanents(lastKnown);
        for (StepOutcome spell : spells) {
            outcome = outcome.plus(spell);
        }
        entry.recordStep(StepKind.RETURN, outcome);
    }

    private void returnToHand(GameData gameData, StackEntry entry, ReturnToHandEffect e, Consumer<Permanent> leaves,
                              Consumer<StepOutcome> spellReturned) {
        if (e.returnsResolvingSpell()) {
            resolveSelfSpell(gameData, entry);
            return;
        }
        if (e.orSuspendedCard() && entry.getTargetZone() == Zone.EXILE) {
            resolveSuspendedCard(gameData, entry);
            return;
        }
        switch (e.subject()) {
            case PermanentSubject.Target ignored -> resolveTarget(gameData, entry, e, leaves, spellReturned);
            case PermanentSubject.Triggering ignored -> {
                bounceTogether(gameData, entry, e,
                        subjectResolutionService.permanents(gameData, entry, e, e.subject()), leaves);
                permanentRemovalService.removeOrphanedAuras(gameData);
            }
            case PermanentSubject.Source ignored -> {
                Permanent source = subjectResolutionService.permanent(gameData, entry, e, e.subject());
                if (source != null) {
                    leaves.accept(source);
                }
                bounceSupport.applyReturnSelfToHand(gameData, entry, source);
            }
            default -> resolveBatch(gameData, entry, e, leaves);
        }
    }

    /**
     * The resolving spell returns itself to its owner's hand instead of going to the graveyard.
     * Normally this is just a marker read once the entry finishes resolving, but an effect that
     * paused for player input earlier in the same resolution (Petals of Insight's "you may"
     * prompt) has already had its spell disposition applied, so the card is fetched back out of
     * the graveyard here.
     */
    private void resolveSelfSpell(GameData gameData, StackEntry entry) {
        entry.setReturnToHandAfterResolving(true);
        if (entry.getCard() == null) {
            return;
        }
        UUID ownerId = entry.getOwnerId();
        List<Card> graveyard = gameData.playerGraveyards.get(ownerId);
        if (graveyard != null && graveyard.remove(entry.getPhysicalCard())) {
            gameData.addCardToHand(ownerId, entry.getPhysicalCard());
        }
    }

    /**
     * Each target of this effect (its target group's slice for an effect bound through
     * {@code target(...).addEffect(...)}, e.g. Leave's "any number of target permanents you own", else the entry's
     * targets; the targets of every group of an effect bound to several, "return target permanent you control and
     * target permanent you don't control") is returned, all as one event; none chosen returns nothing. With {@link ReturnToHandEffect#ofChosenCreatureType()}
     * only a creature of the type chosen while casting returns. A target that is a spell
     * ({@link ReturnToHandEffect#spellFilter()}) leaves the stack for its owner's hand.
     */
    private void resolveTarget(GameData gameData, StackEntry entry, ReturnToHandEffect e, Consumer<Permanent> leaves,
                               Consumer<StepOutcome> spellReturned) {
        PermanentPredicate chosenTypeFilter = null;
        FilterContext filterContext = null;
        if (e.ofChosenCreatureType()) {
            if (entry.getChosenSubtype() == null) {
                return;
            }
            chosenTypeFilter = new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentHasSubtypePredicate(entry.getChosenSubtype())));
            filterContext = FilterContext.of(gameData)
                    .withSourceCardId(entry.getCard().getId())
                    .withSourcePermanentId(entry.getSourcePermanentId())
                    .withSourceControllerId(entry.getControllerId())
                    .withXValue(entry.getXValue());
        }
        List<UUID> boundTargets = entry.targetsOfEveryBoundGroup(e);
        List<UUID> targetIds = boundTargets != null ? boundTargets
                : subjectResolutionService.permanentIds(gameData, entry, e, e.subject());
        List<Permanent> targets = new ArrayList<>();
        for (UUID targetId : targetIds) {
            if (e.spellFilter() != null && gameQueryService.findPermanentById(gameData, targetId) == null) {
                spellReturned.accept(bounceSupport.returnSpellToOwnerHand(gameData, entry, targetId));
                continue;
            }
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && !targets.contains(target)
                    && (chosenTypeFilter == null || predicateEvaluationService.matchesPermanentPredicate(
                    target, chosenTypeFilter, filterContext))) {
                targets.add(target);
            }
        }
        bounceTogether(gameData, entry, e, targets, leaves);

        permanentRemovalService.removeOrphanedAuras(gameData);

        if (e.lifeLoss() > 0) {
            gameOutcomeService.checkWinCondition(gameData);
        }
    }

    private void resolveSuspendedCard(GameData gameData, StackEntry entry) {
        UUID targetId = entry.getTargetId();
        if (targetId == null) {
            return;
        }

        var exiled = gameData.findExiledCard(targetId);
        if (exiled == null || !RemoveTimeCounterFromExiledCardEffectHandler.isSuspended(gameData, exiled)) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription()
                    + " fizzles (target card is no longer suspended)."));
            return;
        }

        gameData.removeFromExile(targetId);
        gameData.addCardToHand(exiled.ownerId(), exiled.card());
        gameLogService.append(gameData, GameLog.textCardText(
                entry.getDescription() + " returns ", exiled.card(), " from exile to its owner's hand."));
    }

    /**
     * Returns {@code permanents} as one event, then performs the
     * controller rider for each, by the controller it had before any of them left.
     */
    private void bounceTogether(GameData gameData, StackEntry entry, ReturnToHandEffect e, List<Permanent> permanents,
                                Consumer<Permanent> leaves) {
        if (permanents.isEmpty()) {
            return;
        }
        Map<Permanent, UUID> controllerIds = new LinkedHashMap<>();
        for (Permanent permanent : permanents) {
            controllerIds.put(permanent, gameQueryService.findPermanentController(gameData, permanent.getId()));
            leaves.accept(permanent);
        }
        departureService.departNow(gameData, DepartureBatch.moving(permanents, Destination.hand()),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    entry.rememberRemovedPermanentController(permanent.getId(), snapshot.controllerId());
                    entry.rememberLastKnownPermanentCard(permanent.getId(), permanent.getCard());
                    if (leftFor == Zone.HAND) {
                        gameLogService.append(gameData,
                                GameLog.cardThen(permanent.getCard(), " is returned to its owner's hand."));
                        log.info("Game {} - {} returned to owner's hand by {}", gameData.id,
                                permanent.getCard().getName(), entry.getCard().getName());
                    }
                }));
        for (UUID controllerId : controllerIds.values()) {
            if (controllerId != null) {
                applyControllerRider(gameData, entry, e, controllerId);
            }
        }
    }

    private void applyControllerRider(GameData gameData, StackEntry entry, ReturnToHandEffect e, UUID controllerId) {
        if (e.drawCount() > 0) {
            playerInteractionSupport.applyDrawCards(gameData, controllerId, e.drawCount());
        }

        if (e.lifeLoss() > 0) {
            // CR 608.2c: "its controller loses N life" follows the bounce, which can take away a replacement the
            // Lich's Duel Mastery sacrifice replacing the loss would have. As a step of its own, that sacrifice asks
            // its CR 616.1 questions without bouncing again.
            if (entry.getResolvingEffectIndex() >= 0) {
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                        List.of(new PlayersLoseLifeEffect(Map.of(controllerId, e.lifeLoss()))));
            } else {
                lifeSupport.applyLifeLoss(gameData, controllerId, e.lifeLoss(), entry.getCard().getName());
            }
        }
    }

    /**
     * Every permanent the subject names leaves as one simultaneous batch; then the optional follow-up resolves when
     * enough of the controller's nontoken permanents returned (Flood of Tears).
     */
    private void resolveBatch(GameData gameData, StackEntry entry, ReturnToHandEffect e, Consumer<Permanent> leaves) {
        PermanentSubject set = e.subject();
        if (set instanceof PermanentSubject.ControlledBy controlledBy) {
            // "With toughness less than the exploited creature's toughness": the amount is fixed now (CR 608.2h).
            set = Subjects.controlledBy(controlledBy.players(), amountEvaluationService.bindAmounts(gameData,
                    controlledBy.filter(), AmountContext.forStackEntry(entry, null)));
        }
        List<Permanent> toReturn = subjectResolutionService.permanents(gameData, entry, e, set);
        toReturn.forEach(leaves);
        int returnedControlledNontokens = bounceAll(gameData, entry, toReturn);
        if (e.thenEffect() != null && returnedControlledNontokens >= e.minimumControlledNontokenCount()) {
            int effectIndex = entry.getEffectsToResolve().indexOf(e);
            if (effectIndex >= 0) {
                entry.insertEffectsToResolve(effectIndex + 1, List.of(e.thenEffect()));
            }
        }
    }

    private int bounceAll(GameData gameData, StackEntry entry, List<Permanent> toReturn) {
        return bounceSupport.applyReturnPermanentsToHand(gameData, entry, toReturn);
    }
}
