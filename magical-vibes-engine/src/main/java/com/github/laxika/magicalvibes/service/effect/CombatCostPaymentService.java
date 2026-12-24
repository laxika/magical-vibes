package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Determines and pays the non-mana costs to attack or block that a {@link CantAttackOrBlockUnlessPaysEffect} with a
 * cost object imposes (the mana ones are charged with the other combat taxes): the total for a declaration is locked
 * in as it is made and paid then (CR 508.1h, 508.1j, 509.1d, 509.1f).
 *
 * <ul>
 *   <li>A {@link TapMultiplePermanentsCost} taps untapped permanents matching its filter that the declaring player
 *       controls and that are not attacking or blocking, not declared in this declaration and not declared as an
 *       attacker earlier this combat (Hollow Warrior). There is no wire selection for it, so the first eligible ones
 *       in battlefield order are tapped. Costs with the same filter are pooled, so each creature pays only one.</li>
 *   <li>A {@link ReturnPermanentToHandCost} (attack only) returns matching permanents the attacking player controls to
 *       their owners' hands (Floodtide Serpent), chosen by that player when more match than are needed; it is paid
 *       after the rest of the declaration's bookkeeping, as it moves permanents off the battlefield. Costs with the
 *       same filter are chosen together, so one permanent never pays two of them.</li>
 *   <li>A {@link SacrificePermanentCost} (attack only) sacrifices matching permanents the attacking player controls
 *       (Leviathan, Exalted Dragon), chosen by that player when more match than are needed, before the return costs.
 *       Costs with the same filter are pooled, so one permanent never pays two of them. Neither the Oracle text nor
 *       the rulings keep a permanent declared as an attacker from paying it.</li>
 * </ul>
 *
 * <p>Besides a creature's own effects, every face-up permanent with its printed abilities imposes its
 * {@link CantAttackOrBlockUnlessPaysEffect#creatures() creatures} form on each matching creature, whoever controls
 * it (Flooded Woodlands: a land for each green attacker), however many abilities that creature has.
 *
 * <p>A creature that can't pay its own costs is left out of the attackable and blockable choices; a declaration
 * whose creatures can't pay together is rejected.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CombatCostPaymentService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ObjectProvider<PermanentChoiceHandlerService> permanentChoiceHandlerServiceProvider;
    private final ObjectProvider<DestructionSupport> destructionSupportProvider;

    /** Whether attacking with {@code creature} costs something other than mana. */
    public boolean hasAttackCost(GameData gameData, Permanent creature) {
        return !costsOf(gameData, creature, true).isEmpty();
    }

    /** Whether blocking with {@code creature} costs something other than mana. */
    public boolean hasBlockCost(GameData gameData, Permanent creature) {
        return !costsOf(gameData, creature, false).isEmpty();
    }

    /** Whether any of the proposed blockers needs another permanent tapped. */
    public boolean hasBlockTapCosts(GameData gameData, Collection<Permanent> blockers) {
        return distinct(blockers).stream().anyMatch(blocker -> costsOf(gameData, blocker, false).stream()
                .anyMatch(TapMultiplePermanentsCost.class::isInstance));
    }

    /** Whether {@code attacker} could pay its own non-mana attack costs if it attacked alone. */
    public boolean canPayAttackCost(GameData gameData, Permanent attacker) {
        return canPayAttackCosts(gameData, controllerOf(gameData, attacker), List.of(attacker));
    }

    /** Whether the declaring player can pay every non-mana attack cost of {@code attackers} together. */
    public boolean canPayAttackCosts(GameData gameData, UUID playerId, Collection<Permanent> attackers) {
        return tapShortfall(gameData, playerId, attackers, idsOf(attackers), true) == null
                && returnShortfall(gameData, playerId, attackers) == null
                && sacrificeShortfall(gameData, playerId, attackers) == null;
    }

    public void validateAttackCosts(GameData gameData, UUID playerId, List<Permanent> attackers) {
        if (tapShortfall(gameData, playerId, attackers, idsOf(attackers), true) != null) {
            throw new IllegalStateException("Not enough untapped creatures to attack");
        }
        Integer required = returnShortfall(gameData, playerId, attackers);
        if (required != null) {
            throw new IllegalStateException("Not enough permanents to return to hand (" + required + " required)");
        }
        required = sacrificeShortfall(gameData, playerId, attackers);
        if (required != null) {
            throw new IllegalStateException("Not enough permanents to sacrifice to attack (" + required + " required)");
        }
    }

    /** Taps the permanents the declared attackers' tap costs need. */
    public void payAttackTapCosts(GameData gameData, UUID playerId, List<Permanent> attackers) {
        tap(gameData, playerId, totals(gameData, attackers, true, TapMultiplePermanentsCost.class),
                idsOf(attackers), "attack");
    }

    /**
     * Sacrifices the permanents the declared attackers' sacrifice costs need, asking the attacking player to choose
     * when more match than are needed.
     */
    public void payAttackSacrificeCosts(GameData gameData, UUID playerId, List<Permanent> attackers) {
        totals(gameData, attackers, true, SacrificePermanentCost.class)
                .forEach((filter, count) -> sacrificeMatching(gameData, playerId, count, filter));
    }

    /**
     * Returns the permanents the declared attackers' return costs need, asking the attacking player to choose when
     * more match than are needed.
     */
    public void payAttackReturnCosts(GameData gameData, UUID playerId, List<Permanent> attackers) {
        totals(gameData, attackers, true, ReturnPermanentToHandCost.class)
                .forEach((filter, count) -> returnMatching(gameData, playerId, count, filter));
    }

    /** Whether {@code blocker} could pay its own non-mana block costs if it blocked alone. */
    public boolean canPayBlockCost(GameData gameData, Permanent blocker) {
        Set<UUID> declaredIds = new HashSet<>();
        gameData.forEachPermanent((ignored, permanent) -> {
            if (permanent.isAttacking() || permanent.isBlocking()) {
                declaredIds.add(permanent.getId());
            }
        });
        declaredIds.add(blocker.getId());
        return tapShortfall(gameData, controllerOf(gameData, blocker), List.of(blocker), declaredIds, false) == null;
    }

    /** Whether the defending player can pay every non-mana block cost of the whole blocker group together. */
    public boolean canPayBlockCosts(GameData gameData, UUID playerId, Collection<Permanent> attackingPermanents,
                                    Collection<Permanent> blockers) {
        return tapShortfall(gameData, playerId, distinct(blockers), blockDeclaredIds(attackingPermanents, blockers),
                false) == null;
    }

    public void validateBlockCosts(GameData gameData, UUID playerId, List<Permanent> attackingPermanents,
                                   Collection<Permanent> blockers) {
        if (!canPayBlockCosts(gameData, playerId, attackingPermanents, blockers)) {
            throw new IllegalStateException("Not enough untapped creatures to block");
        }
    }

    public void payBlockCosts(GameData gameData, UUID playerId, List<Permanent> attackingPermanents,
                              Collection<Permanent> blockers) {
        tap(gameData, playerId, totals(gameData, distinct(blockers), false, TapMultiplePermanentsCost.class),
                blockDeclaredIds(attackingPermanents, blockers), "block");
    }

    private List<CostEffect> costsOf(GameData gameData, Permanent creature, boolean attacking) {
        List<CostEffect> costs = new ArrayList<>();
        for (CardEffect effect : gameQueryService.combatCostEffects(gameData, creature)) {
            if (effect instanceof CantAttackOrBlockUnlessPaysEffect unlessPays && unlessPays.nonManaCostOf(attacking)) {
                costs.add(unlessPays.cost());
            }
        }
        gameQueryService.withQueryScope(gameData, () -> {
            gameData.forEachPermanent((ignored, source) -> {
                if (source.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, source)) {
                    return;
                }
                for (CardEffect effect : source.getCard().getStaticEffects()) {
                    if (effect instanceof CantAttackOrBlockUnlessPaysEffect unlessPays
                            && unlessPays.chargesCreaturesOn(attacking)
                            && predicateEvaluationService.matchesPermanentPredicate(gameData, creature,
                            unlessPays.creatures())) {
                        costs.add(unlessPays.cost());
                    }
                }
            });
            return null;
        });
        return costs;
    }

    /** How many permanents each filter's costs of {@code kind} need over the given creatures, by filter. */
    private Map<PermanentPredicate, Integer> totals(GameData gameData, Collection<Permanent> creatures,
                                                    boolean attacking, Class<? extends CostEffect> kind) {
        Map<PermanentPredicate, Integer> totals = new LinkedHashMap<>();
        for (Permanent creature : creatures) {
            for (CostEffect cost : costsOf(gameData, creature, attacking)) {
                if (cost instanceof TapMultiplePermanentsCost tap && kind == TapMultiplePermanentsCost.class) {
                    totals.merge(tap.filter(), ((Fixed) tap.count()).value(), Integer::sum);
                } else if (cost instanceof ReturnPermanentToHandCost toHand
                        && kind == ReturnPermanentToHandCost.class) {
                    totals.merge(toHand.filter(), toHand.count(), Integer::sum);
                } else if (cost instanceof SacrificePermanentCost sacrifice
                        && kind == SacrificePermanentCost.class) {
                    totals.merge(sacrifice.filter(), sacrifice.count(), Integer::sum);
                }
            }
        }
        return totals;
    }

    /** The first tap requirement the player can't meet, or {@code null} when every one can be met. */
    private Integer tapShortfall(GameData gameData, UUID playerId, Collection<Permanent> creatures,
                                 Set<UUID> declaredIds, boolean attacking) {
        for (Map.Entry<PermanentPredicate, Integer> total
                : totals(gameData, creatures, attacking, TapMultiplePermanentsCost.class).entrySet()) {
            if (tapSources(gameData, playerId, total.getKey(), declaredIds).size() < total.getValue()) {
                return total.getValue();
            }
        }
        return null;
    }

    /** The first return requirement the player can't meet, or {@code null} when every one can be met. */
    private Integer returnShortfall(GameData gameData, UUID playerId, Collection<Permanent> attackers) {
        for (Map.Entry<PermanentPredicate, Integer> total
                : totals(gameData, attackers, true, ReturnPermanentToHandCost.class).entrySet()) {
            if (returnCandidates(gameData, playerId, total.getKey()).size() < total.getValue()) {
                return total.getValue();
            }
        }
        return null;
    }

    /** The first sacrifice requirement the player can't meet, or {@code null} when every one can be met. */
    private Integer sacrificeShortfall(GameData gameData, UUID playerId, Collection<Permanent> attackers) {
        for (Map.Entry<PermanentPredicate, Integer> total
                : totals(gameData, attackers, true, SacrificePermanentCost.class).entrySet()) {
            if (sacrificeCandidates(gameData, playerId, total.getKey()).size() < total.getValue()) {
                return total.getValue();
            }
        }
        return null;
    }

    private void tap(GameData gameData, UUID playerId, Map<PermanentPredicate, Integer> totals, Set<UUID> declaredIds,
                     String action) {
        Set<UUID> usedIds = new HashSet<>(declaredIds);
        totals.forEach((filter, required) -> {
            List<Permanent> sources = tapSources(gameData, playerId, filter, usedIds);
            if (sources.size() < required) {
                throw new IllegalStateException("Not enough untapped creatures to " + action);
            }
            for (Permanent source : sources.subList(0, required)) {
                source.tap();
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(source, null, true));
                usedIds.add(source.getId());
            }
        });
    }

    private List<Permanent> tapSources(GameData gameData, UUID playerId, PermanentPredicate filter,
                                       Set<UUID> excludedIds) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped()
                        && !permanent.isAttacking()
                        && !permanent.isBlocking()
                        && !CombatHistory.attacked(gameData.turnHistory(), permanent.getId())
                        && !excludedIds.contains(permanent.getId())
                        && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter))
                .toList();
    }

    private List<Permanent> returnCandidates(GameData gameData, UUID playerId, PermanentPredicate filter) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)
                        && !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
    }

    private void returnMatching(GameData gameData, UUID playerId, int count, PermanentPredicate filter) {
        List<Permanent> candidates = returnCandidates(gameData, playerId, filter);
        if (candidates.size() > count) {
            playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    candidates.stream().map(Permanent::getId).toList(), count,
                    new MultiPermanentChoiceContext.ReturnToHandAttackCost(count),
                    "Choose " + count + " permanent" + (count == 1 ? "" : "s")
                            + " to return to hand as an attack cost.");
            return;
        }
        String playerName = gameData.playerIdToName.get(playerId);
        List<Permanent> returning = candidates.subList(0, Math.min(count, candidates.size()));
        departureService.departNow(gameData, DepartureBatch.moving(returning, Destination.hand()),
                DepartureService.Hooks.afterEach((intent, toReturn, snapshot, leftFor) -> {
                    if (leftFor == Zone.HAND) {
                        gameLogService.append(gameData,
                                GameLog.textCardText(playerName + " returns ", toReturn.getCard(), " to hand."));
                        log.info("Game {} - {} returns {} to hand to attack", gameData.id, playerName,
                                toReturn.getCard().getName());
                    }
                }));
    }

    private List<Permanent> sacrificeCandidates(GameData gameData, UUID playerId, PermanentPredicate filter) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)
                        && !gameQueryService.cantBeChosenToSacrifice(gameData, permanent, filter))
                .toList();
    }

    private void sacrificeMatching(GameData gameData, UUID playerId, int count, PermanentPredicate filter) {
        List<Permanent> candidates = sacrificeCandidates(gameData, playerId, filter);
        if (candidates.size() > count) {
            playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    candidates.stream().map(Permanent::getId).toList(), count,
                    new MultiPermanentChoiceContext.SacrificeAttackCost(count),
                    "Choose " + count + " permanent" + (count == 1 ? "" : "s")
                            + " to sacrifice as an attack cost.");
            return;
        }
        List<Permanent> toSacrifice = candidates.subList(0, Math.min(count, candidates.size()));
        if (toSacrifice.isEmpty()) {
            return;
        }
        // The forced payment is the same answer as choosing every candidate, so its death replacements are chosen
        // before any of them leaves (CR 616.1), and the payment is completed again with them.
        PendingInteraction.MultiPermanentChoice payment = new PendingInteraction.MultiPermanentChoice(playerId,
                toSacrifice.stream().map(Permanent::getId).toList(), count,
                new MultiPermanentChoiceContext.SacrificeAttackCost(count), "");
        permanentChoiceHandlerServiceProvider.getObject().runAskingDeathReplacementsFirst(gameData, () -> {
            destructionSupportProvider.getObject().sacrificeTogether(gameData, toSacrifice, playerId);
            permanentRemovalService.removeOrphanedAuras(gameData);
        }, new GameData.ContinuationReplay(new Player(playerId, gameData.playerIdToName.get(playerId)), payment,
                payment.validIds()));
    }

    private UUID controllerOf(GameData gameData, Permanent permanent) {
        return gameQueryService.findPermanentController(gameData, permanent.getId());
    }

    private static Set<UUID> blockDeclaredIds(Collection<Permanent> attackingPermanents,
                                              Collection<Permanent> blockers) {
        Set<UUID> declaredIds = idsOf(attackingPermanents);
        blockers.forEach(blocker -> declaredIds.add(blocker.getId()));
        return declaredIds;
    }

    private static Set<UUID> idsOf(Collection<Permanent> permanents) {
        Set<UUID> ids = new LinkedHashSet<>();
        permanents.forEach(permanent -> ids.add(permanent.getId()));
        return ids;
    }

    private static List<Permanent> distinct(Collection<Permanent> permanents) {
        Set<UUID> seen = new HashSet<>();
        return permanents.stream().filter(permanent -> seen.add(permanent.getId())).toList();
    }
}
