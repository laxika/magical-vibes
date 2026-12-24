package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentPower;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.LandEquilibriumSupport;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CelestialJudgmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.MaySacrificeForCounterSupport;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A permanent chosen to be sacrificed, destroyed or kept while the rest die:
 * <ul>
 *   <li>the creature sacrificed for an "each player sacrifices" effect, the creature a resolving effect destroys
 *       (or exiles) for its chooser, the creature an exploit ability sacrifices (CR 702.110b), the permanent
 *       sacrificed for a "sacrifice a permanent, then / when you do" effect, the permanent sacrificed for a "you may
 *       sacrifice … put counters on this" ability, the nonland permanent sacrificed to Torment of Hailfire;</li>
 *   <li>the legend kept by the legend rule, the others put into their owners' graveyards (CR 704.5j);</li>
 *   <li>the land sacrificed for a Land Equilibrium replacement, then the next one or the land play's entry;</li>
 *   <li>the creature Celestial Judgment keeps for a power, then the next power or the destruction.</li>
 * </ul>
 * Each but the exile changes nothing before it kills, so a creature's competing death replacements are asked about
 * first (CR 616.1) and the answer is applied again once they are chosen. Each ends with
 * {@link Epilogue#SBA_MAY_THEN_AUTO_PASS} ({@link Epilogue#NONE} when an exploit trigger, the next Land Equilibrium
 * sacrifice or the land's entry asked something; Celestial Judgment ends with
 * {@link Epilogue#SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES} unless it asked the next power). A chosen permanent that is
 * gone, and a synchronous follow-up with no resolution to put it in, are refused and the prompt stays.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KillingChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DestructionSupport destructionSupport;
    private final DepartureService departureService;
    private final ExileSupport exileSupport;
    private final MaySacrificeForCounterSupport maySacrificeForCounterSupport;
    private final BattlefieldEntryService battlefieldEntryService;
    private final CelestialJudgmentEffectHandler celestialJudgmentEffectHandler;
    private final ObjectProvider<LandEquilibriumSupport> landEquilibriumSupport;
    private final ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.SacrificeCreature.class,
                PermanentChoiceContext.LegendRule.class,
                PermanentChoiceContext.DestroyChosenCreature.class,
                PermanentChoiceContext.LandEquilibriumSacrifice.class,
                PermanentChoiceContext.MaySacrificeForCounterOnSource.class,
                PermanentChoiceContext.ExploitSacrifice.class,
                PermanentChoiceContext.SacrificePermanentThen.class,
                PermanentChoiceContext.TormentSacrifice.class,
                PermanentChoiceContext.CelestialJudgmentChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenId);
        switch (context) {
            case PermanentChoiceContext.SacrificeCreature ignored -> requireExists(chosen,
                    "Target creature no longer exists");
            case PermanentChoiceContext.DestroyChosenCreature ignored -> requireExists(chosen,
                    "Target creature no longer exists");
            case PermanentChoiceContext.ExploitSacrifice ignored -> requireExists(chosen,
                    "Chosen creature no longer exists");
            case PermanentChoiceContext.LandEquilibriumSacrifice landEquilibrium -> {
                if (chosen == null
                        || !gameData.playerBattlefields.getOrDefault(landEquilibrium.sacrificingPlayerId(), List.of())
                        .contains(chosen)
                        || !gameQueryService.isLand(gameData, chosen)) {
                    throw new IllegalStateException("Chosen land no longer exists");
                }
            }
            case PermanentChoiceContext.SacrificePermanentThen then -> {
                requireExists(chosen, "Chosen permanent no longer exists");
                if (!then.reflexive() && then.thenEffect() != null && gameData.pendingEffectResolutionEntry == null) {
                    throw new IllegalStateException("No pending effect resolution for synchronous sacrifice follow-up");
                }
            }
            default -> {
            }
        }
    }

    private static void requireExists(Permanent chosen, String gone) {
        if (chosen == null) {
            throw new IllegalStateException(gone);
        }
    }

    @Override
    public boolean killsBeforeChangingAnything(PermanentChoiceContext context, UUID chosenId) {
        return !(context instanceof PermanentChoiceContext.DestroyChosenCreature destroy && destroy.exile());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.SacrificeCreature ctx -> sacrificeCreature(gameData, chosenId, ctx);
            case PermanentChoiceContext.LegendRule ctx -> legendRule(gameData, player.getId(), chosenId, ctx);
            case PermanentChoiceContext.DestroyChosenCreature ctx -> destroyChosenCreature(gameData, chosenId, ctx);
            case PermanentChoiceContext.LandEquilibriumSacrifice ctx ->
                    landEquilibriumSacrifice(gameData, chosenId, ctx);
            case PermanentChoiceContext.MaySacrificeForCounterOnSource ctx ->
                    maySacrificeForCounterOnSource(gameData, chosenId, ctx);
            case PermanentChoiceContext.ExploitSacrifice ctx -> exploitSacrifice(gameData, chosenId, ctx);
            case PermanentChoiceContext.SacrificePermanentThen ctx -> sacrificePermanentThen(gameData, chosenId, ctx);
            case PermanentChoiceContext.TormentSacrifice ctx -> tormentSacrifice(gameData, chosenId, ctx);
            case PermanentChoiceContext.CelestialJudgmentChoice ctx -> {
                celestialJudgmentEffectHandler.completeChoice(gameData, chosenId, ctx);
                yield gameData.interaction.isAwaitingInput()
                        ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not a sacrifice or destroy choice: " + context);
        };
    }

    /**
     * Keeps {@code permanentId} and puts the other legends of the choice into their owners' graveyards, one event
     * (CR 704.5j). The removals can cascade (a lost anthem making marked damage lethal) and another legend violation
     * may still exist: the epilogue checks state-based actions again, which repeats until settled, and resumes any
     * resolution parked by a mid-effect legend check.
     */
    private Epilogue legendRule(GameData gameData, UUID playerId, UUID permanentId,
                                PermanentChoiceContext.LegendRule legendRule) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        List<Permanent> toRemove = new ArrayList<>();
        for (Permanent perm : battlefield) {
            // Legends exempt from the rule (e.g. Cadric's tokens) were never candidates and stay
            if (legendRule.candidateIds().contains(perm.getId()) && !perm.getId().equals(permanentId)) {
                toRemove.add(perm);
            }
        }
        departureService.departNow(gameData, DepartureBatch.of(toRemove.stream()
                        .map(perm -> new DepartureIntent(perm.getId(), DepartureCause.OTHER))
                        .toList()),
                DepartureService.Hooks.afterEach((intent, perm, snapshot, leftFor) -> {
                    if (leftFor == null) {
                        return;
                    }
                    gameLogService.append(gameData,
                            GameLog.cardThen(perm.getCard(), " is put into the graveyard (legend rule)."));
                    log.info("Game {} - {} sent to graveyard by legend rule", gameData.id, perm.getCard().getName());
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * Sacrifices the chosen creature. The choice was begun mid-resolution (Fleshbag Marauder's "each player
     * sacrifices"), so the epilogue resumes the parked resolution, else the spell's remaining effects are dropped.
     */
    private Epilogue sacrificeCreature(GameData gameData, UUID permanentId,
                                       PermanentChoiceContext.SacrificeCreature sacrificeCreature) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        destructionSupport.sacrificeAndLog(gameData, target, sacrificeCreature.sacrificingPlayerId());
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * Destroys (or exiles) the chosen creature, begun mid-resolution by an opponent- or target-player-chooses effect;
     * the epilogue resumes the parked resolution.
     */
    private Epilogue destroyChosenCreature(GameData gameData, UUID permanentId,
                                           PermanentChoiceContext.DestroyChosenCreature context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (context.exile()) {
            Card exiledCard = target.getCard();
            if (context.sourcePermanentId() != null && context.sourceCard() != null) {
                exileSupport.exilePermanentAndTrackWithSource(
                        gameData, target, context.sourcePermanentId(), context.sourceCard());
            } else {
                permanentRemovalService.removePermanentToExile(gameData, target);
                gameLogService.append(gameData, GameLog.cardThen(exiledCard, " is exiled."));
                log.info("Game {} - {} exiles {}", gameData.id, context.sourceCardName(), exiledCard.getName());
                permanentRemovalService.removeOrphanedAuras(gameData);
            }
        } else {
            destructionSupport.tryDestroyAndLog(gameData, target, context.sourceCardName(),
                    context.cannotBeRegenerated());
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * Sacrifices the chosen land for one Land Equilibrium replacement, then applies the next one; when none is left,
     * the land play's entry abilities and "plays a land" triggers follow.
     */
    private Epilogue landEquilibriumSacrifice(GameData gameData, UUID permanentId,
                                              PermanentChoiceContext.LandEquilibriumSacrifice context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        destructionSupport.sacrificeAndLog(gameData, target, context.sacrificingPlayerId());
        if (landEquilibriumSupport.getObject().beginNext(gameData, context.sacrificingPlayerId(),
                context.enteringCard(), context.landPlayZone(), context.remainingReplacements() - 1)) {
            return Epilogue.NONE;
        }

        if (context.landPlayZone() != null) {
            battlefieldEntryService.processLandETBEffects(
                    gameData, context.sacrificingPlayerId(), context.enteringCard());
            ActionEvents.landPlayed(
                    gameData, context.sacrificingPlayerId(), context.enteringCard(), context.landPlayZone());
        }
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /** Sacrifices the chosen permanent and puts the counters it buys on the source. */
    private Epilogue maySacrificeForCounterOnSource(GameData gameData, UUID permanentId,
                                                    PermanentChoiceContext.MaySacrificeForCounterOnSource context) {
        if (context.counterAmount() instanceof SacrificedPermanentPower) {
            maySacrificeForCounterSupport.sacrificeThenAddCountersEqualToPower(
                    gameData, context.controllerId(), permanentId, context.sourcePermanentId(),
                    context.counterType());
        } else if (context.counterAmount() instanceof Fixed fixed) {
            maySacrificeForCounterSupport.sacrificeThenAddCounters(
                    gameData, context.controllerId(), permanentId, context.sourcePermanentId(),
                    context.counterType(), fixed.value());
        } else {
            throw new IllegalArgumentException("Unsupported counter amount for may-sacrifice choice: "
                    + context.counterAmount().getClass().getSimpleName());
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * Sacrifices the creature an exploit ability chose, recording what the resolving entry needs of it, and makes the
     * exploit permanent have exploited it when it was on the battlefield as the ability started resolving
     * (CR 702.110b).
     */
    private Epilogue exploitSacrifice(GameData gameData, UUID permanentId,
                                      PermanentChoiceContext.ExploitSacrifice ctx) {
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);

        Card exploitedCard = permanentRemovalService.snapshotEffectivePermanentCard(gameData, toSacrifice);
        Permanent sacrificedSnapshot = new Permanent(toSacrifice);
        int sacrificedPower = gameQueryService.getEffectivePower(gameData, toSacrifice);
        int sacrificedColorCount = gameQueryService.getEffectiveColors(gameData, toSacrifice).size();
        int sacrificedToughness = gameQueryService.getEffectiveToughness(gameData, toSacrifice);
        StackEntry originalEntry = gameData.pendingEffectResolutionEntry;
        if (originalEntry != null) {
            originalEntry.setSacrificedPermanentSnapshot(sacrificedSnapshot);
            originalEntry.setSacrificedPower(sacrificedPower);
            originalEntry.setSacrificedColorCount(sacrificedColorCount);
            originalEntry.setSacrificedToughness(sacrificedToughness);
        }

        destructionSupport.sacrificeAndLog(gameData, toSacrifice, ctx.controllerId());

        // "Exploits a creature" only if the exploit permanent was on the battlefield as the ability started
        // resolving (sacrificing itself still counts).
        if (ctx.sourceStillOnBattlefield()) {
            gameData.exploitedPermanentIdsBySource
                    .computeIfAbsent(ctx.sourcePermanentId(), ignored -> ConcurrentHashMap.newKeySet())
                    .add(toSacrifice.getId());
            // The exploit ability belongs to the exploiting permanent's controller when the exploit happens,
            // which can differ from the player who chose the sacrifice (Profaner of the Dead under Illusory Gains).
            UUID exploitController = gameQueryService.findPermanentController(gameData, ctx.sourcePermanentId());
            ActionEvents.exploited(gameData, ctx.sourceCard(),
                    exploitController != null ? exploitController : ctx.controllerId(), ctx.sourcePermanentId(),
                    ctx.controllerId(), ctx.sourcePermanent(), exploitedCard, sacrificedPower);
            if (gameData.interaction.isAwaitingInput()) {
                return Epilogue.NONE;
            }
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * Sacrifices the chosen permanent, recording its last known characteristics on the resolving entry, then puts the
     * follow-up next in the resolution, or, for "when you do", makes the reflexive ability that goes on the stack
     * (CR 603.12).
     */
    private Epilogue sacrificePermanentThen(GameData gameData, UUID permanentId,
                                            PermanentChoiceContext.SacrificePermanentThen ctx) {
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);

        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) {
            sourcePermanentId = gameData.playerBattlefields.get(ctx.controllerId()).stream()
                    .filter(permanent -> permanent.getOriginalCard().getId().equals(ctx.sourceCard().getId()))
                    .map(Permanent::getId)
                    .findFirst()
                    .orElse(null);
        }
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        StackEntry originalEntry = gameData.pendingEffectResolutionEntry;
        Permanent sourcePermanentSnapshot = sourcePermanent == null
                ? originalEntry == null ? null : originalEntry.getSourcePermanentSnapshot()
                : new Permanent(sourcePermanent);

        int sacrificedPower = gameQueryService.getEffectivePower(gameData, toSacrifice);
        int sacrificedColorCount = gameQueryService.getEffectiveColors(gameData, toSacrifice).size();
        int sacrificedToughness = gameQueryService.getEffectiveToughness(gameData, toSacrifice);
        Permanent sacrificedSnapshot = new Permanent(toSacrifice);
        Set<CardType> sacrificedTypes = gameQueryService.getEffectiveCardTypes(gameData, toSacrifice);
        Card sacrificedCharacteristics = toSacrifice.getCard().createRuntimeCopy();
        sacrificedCharacteristics.setType(sacrificedTypes.stream().findFirst().orElse(null));
        sacrificedCharacteristics.setAdditionalTypes(Set.copyOf(sacrificedTypes));
        sacrificedCharacteristics.setSubtypes(
                permanentRemovalService.snapshotEffectivePermanentCard(gameData, toSacrifice).getSubtypes());
        sacrificedCharacteristics.freeze();
        sacrificedSnapshot.setCard(sacrificedCharacteristics);
        if (originalEntry != null) {
            originalEntry.setSacrificedPermanentSnapshot(sacrificedSnapshot);
            originalEntry.setSacrificedPower(sacrificedPower);
            originalEntry.setSacrificedColorCount(sacrificedColorCount);
            originalEntry.setSacrificedToughness(sacrificedToughness);
        }

        destructionSupport.sacrificeAndLog(gameData, toSacrifice, ctx.controllerId());

        if (!ctx.reflexive()) {
            if (ctx.thenEffect() != null) {
                int followUpIndex = originalEntry.getResolvingEffectIndex() >= 0
                        ? originalEntry.getResolvingEffectIndex() + 1
                        : gameData.pendingEffectResolutionIndex;
                originalEntry.insertEffectsToResolve(followUpIndex, List.of(ctx.thenEffect()));
                gameData.pendingEffectResolutionIndex = followUpIndex;
            }
            return Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }

        // A null thenEffect means a bare "sacrifice a permanent" with no follow-up.
        if (ctx.thenEffect() == null) {
            return Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }
        // "When you do" is an ability of its own (CR 603.12): it records what the resolving entry was about and the
        // permanent sacrificed, and the stack door announces its mode and chooses its targets as it goes on the stack
        // (CR 603.3c, 603.3d).
        List<CardEffect> recordEffects = List.of(ctx.thenEffect());
        StackEntry record = originalEntry != null
                ? ReflexiveAbilitySupport.record(gameData, originalEntry, recordEffects,
                        ctx.sourceCard().getName() + "'s effect", sourcePermanentId)
                : TriggeredAbilityStackService.madeAbility(ctx.sourceCard(), ctx.controllerId(),
                        ctx.sourceCard().getName() + "'s effect", recordEffects, 0, sourcePermanentId);
        if (originalEntry != null && originalEntry.getTargetCardIds() != null
                && !originalEntry.getTargetCardIds().isEmpty()
                && ctx.thenEffect().targetSpec().declaredTarget() == null
                && ctx.sourceCard().getEffectTargetIndex(ctx.thenEffect()) < 0) {
            // "Those cards": the cards the resolving entry targeted, which an ability that chooses no target of its
            // own acts on.
            record.setTargetCardIds(new ArrayList<>(originalEntry.getTargetCardIds()));
        }
        record.setSacrificedPermanentSnapshot(sacrificedSnapshot);
        record.setSacrificedPower(sacrificedPower);
        record.setSacrificedColorCount(sacrificedColorCount);
        record.setSacrificedToughness(sacrificedToughness);
        record.setSourcePermanentSnapshot(sourcePermanentSnapshot);
        triggeredAbilityStackService.getObject().putMade(gameData, record);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * Torment of Hailfire: the chosen nonland permanent is sacrificed (or, while the opponents' sacrifices are
     * deferred, noted for the current opponent), then the paused spell resumes.
     */
    private Epilogue tormentSacrifice(GameData gameData, UUID permanentId,
                                      PermanentChoiceContext.TormentSacrifice ctx) {
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        if (toSacrifice != null && gameData.torment.active && gameData.torment.deferred
                && ctx.playerId().equals(gameData.torment.currentOpponentId)) {
            gameData.torment.chosenSacrifices.add(permanentId);
        } else if (toSacrifice != null) {
            destructionSupport.sacrificeAndLog(gameData, toSacrifice, ctx.playerId());
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
