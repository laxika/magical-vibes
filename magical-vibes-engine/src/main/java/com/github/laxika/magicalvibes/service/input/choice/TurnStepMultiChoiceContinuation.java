package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Permanents chosen in a player's untap step or upkeep:
 * <ul>
 *   <li>the permanents an untap lock (Static Orb, Stoic Angel) lets untap, no more of those a lock counts than it
 *       allows; the untap step then goes on by itself ({@link Epilogue#NONE});</li>
 *   <li>the tapped creatures a player pays mana for each of to untap (Magnetic Mountain), when they can pay for them
 *       all; it ends keeping the priority passes;</li>
 *   <li>the tokens Tetravus exiles for +1/+1 counters on itself; it ends keeping the priority passes after
 *       state-based actions.</li>
 * </ul>
 */
@Slf4j
@Component
public class TurnStepMultiChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final TapUntapSupport tapUntapSupport;
    private final TurnProgressionService turnProgressionService;
    private final ObjectProvider<ManaSpendRules> manaSpendRules;
    private final ObjectProvider<ResolutionCostPaymentService> resolutionCostPaymentService;

    public TurnStepMultiChoiceContinuation(GameQueryService gameQueryService, GameLogService gameLogService,
                                           PredicateEvaluationService predicateEvaluationService,
                                           PermanentRemovalService permanentRemovalService,
                                           DepartureService departureService,
                                           SimultaneousCounterSupport simultaneousCounterSupport,
                                           TapUntapSupport tapUntapSupport,
                                           TurnProgressionService turnProgressionService,
                                           ObjectProvider<ManaSpendRules> manaSpendRules,
                                           ObjectProvider<ResolutionCostPaymentService> resolutionCostPaymentService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.permanentRemovalService = permanentRemovalService;
        this.departureService = departureService;
        this.simultaneousCounterSupport = simultaneousCounterSupport;
        this.tapUntapSupport = tapUntapSupport;
        this.turnProgressionService = turnProgressionService;
        this.manaSpendRules = manaSpendRules;
        this.resolutionCostPaymentService = resolutionCostPaymentService;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.StaticOrbUntap.class,
                MultiPermanentChoiceContext.PayManaPerCreatureUntap.class,
                MultiPermanentChoiceContext.ExileTetraviteTokensPutCountersOnSource.class);
    }

    /** Every untap lock binding at once caps how many of the permanents it counts may untap. */
    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (!(context instanceof MultiPermanentChoiceContext.StaticOrbUntap orbUntap)) {
            return;
        }
        for (var restriction : orbUntap.remainingRestrictions()) {
            long matching = permanentIds.stream()
                    .map(id -> gameQueryService.findPermanentById(gameData, id))
                    .filter(Objects::nonNull)
                    .filter(perm -> restriction.filter() == null
                            || predicateEvaluationService.matchesPermanentPredicate(
                            gameData, perm, restriction.filter()))
                    .count();
            if (matching > restriction.maxUntap()) {
                throw new IllegalStateException("At most " + restriction.maxUntap()
                        + " of these permanents can untap");
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.StaticOrbUntap ctx -> {
                untapUnderLock(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.PayManaPerCreatureUntap ctx -> {
                payManaPerCreatureUntap(gameData, permanentIds, ctx);
                yield Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.ExileTetraviteTokensPutCountersOnSource ctx -> {
                exileTetraviteTokens(gameData, permanentIds, ctx);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not an untap step or upkeep multi-permanent choice: "
                    + context);
        };
    }

    private void untapUnderLock(GameData gameData, List<UUID> permanentIds,
                                MultiPermanentChoiceContext.StaticOrbUntap context) {
        UUID activePlayerId = context.activePlayerId();

        List<Card> untappedCards = new ArrayList<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null) {
                untappedCards.add(perm.getCard());
            }
        }
        String playerName = gameData.playerIdToName.get(activePlayerId);
        if (untappedCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " untaps no permanents (untap lock)."));
        } else {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(playerName + " untaps "), untappedCards)
                            .text(" (untap lock).").build());
        }

        // Resume the untap step: of the permanents matching the lock's filter only the chosen ones
        // untap; permanents the filter excludes untap normally, and the rest of the untap-step
        // bookkeeping and turn advance proceed as normal.
        turnProgressionService.resumeStaticOrbUntap(gameData, activePlayerId, new HashSet<>(permanentIds),
                context.filter(), context.remainingRestrictions(), context.excludedIds());
    }

    private void payManaPerCreatureUntap(GameData gameData, List<UUID> permanentIds,
                                         MultiPermanentChoiceContext.PayManaPerCreatureUntap context) {
        UUID actingPlayerId = context.actingPlayerId();
        String playerName = gameData.playerIdToName.get(actingPlayerId);

        if (permanentIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " untaps no creatures."));
            return;
        }
        ManaCost cost = new ManaCost(context.manaCost());
        ManaPool pool = gameData.playerManaPools.get(actingPlayerId);
        boolean canPay = pool != null;
        ManaPool remaining = canPay ? new ManaPool(pool) : null;
        ManaSpendContext spendContext = canPay
                ? ManaSpendRules.contextFor(manaSpendRules.getObject(), gameData, actingPlayerId, pool,
                new ManaPaidFor.ResolutionCost()) : null;
        for (int i = 0; canPay && i < permanentIds.size(); i++) {
            canPay = cost.canPayResolutionCost(remaining, spendContext);
            if (canPay) {
                cost.payResolutionCost(remaining, spendContext, 0);
            }
        }
        if (!canPay) {
            gameLogService.append(gameData, GameLog.text(playerName
                    + " can't pay " + context.manaCost() + " per creature — untaps no creatures."));
            return;
        }
        for (int i = 0; i < permanentIds.size(); i++) {
            // A tax paid to the ability's controller (Tax Taker).
            resolutionCostPaymentService.getObject().payManaFromPool(gameData, actingPlayerId, cost,
                    context.taxingPlayerId());
        }
        List<Card> untappedCards = new ArrayList<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null && tapUntapSupport.untapPermanent(gameData, perm)) {
                untappedCards.add(perm.getCard());
            }
        }
        gameLogService.append(gameData,
                appendCards(GameLog.builder().text(playerName + " pays " + context.manaCost()
                        + " per creature and untaps "), untappedCards).text(".").build());
        log.info("Game {} - {} pays {} per creature to untap {} creature(s)", gameData.id, playerName,
                context.manaCost(), untappedCards.size());
    }

    private void exileTetraviteTokens(GameData gameData, List<UUID> permanentIds,
                                      MultiPermanentChoiceContext.ExileTetraviteTokensPutCountersOnSource context) {
        UUID sourceId = context.sourcePermanentId();
        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        String sourceName = source != null ? source.getCard().getName() : "Tetravus";
        Set<UUID> created = gameData.sourceCreatedTokens.get(sourceId);

        List<Permanent> tokens = permanentIds.stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .toList();
        List<Permanent> exiledTokens = new ArrayList<>();
        departureService.departNow(gameData, DepartureBatch.moving(tokens, Destination.exile()),
                DepartureService.Hooks.afterEach((intent, token, snapshot, leftFor) -> {
                    if (leftFor == Zone.EXILE) {
                        exiledTokens.add(token);
                        if (created != null) {
                            created.remove(token.getId());
                        }
                    }
                }));
        int exiled = exiledTokens.size();
        if (exiled == 0) {
            return;
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
        GameLog.Builder tetraviteLog = GameLog.builder().text(
                exiled + " token" + (exiled == 1 ? "" : "s") + " created with ");
        if (source != null) {
            tetraviteLog.card(source.getCard());
        } else {
            tetraviteLog.text(sourceName);
        }
        gameLogService.append(gameData, tetraviteLog.text((exiled == 1 ? " is" : " are") + " exiled.").build());
        // "Put that many +1/+1 counters on this creature" — only if the source is still around.
        if (source != null) {
            simultaneousCounterSupport.putOn(gameData, gameData.pendingEffectResolutionEntry, source,
                    CounterType.PLUS_ONE_PLUS_ONE, exiled,
                    gameQueryService.findPermanentController(gameData, sourceId));
        }
        log.info("Game {} - {} tokens created with {} exiled to add +1/+1 counters",
                gameData.id, exiled, sourceName);
    }

    /** Appends {@code cards} as comma-separated card segments (each hoverable) to {@code builder}. */
    private static GameLog.Builder appendCards(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
        return builder;
    }
}
