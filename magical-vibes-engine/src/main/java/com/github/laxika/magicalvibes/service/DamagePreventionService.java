package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.effect.DamagePutsCountersInsteadEffect;
import com.github.laxika.magicalvibes.model.effect.DamageRemovesCountersInsteadEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetCreatureInsteadOfNextDamageEffect;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageHealingEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesDamageReductionEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToControllerPerClericEffect;
import com.github.laxika.magicalvibes.model.effect.PreventXDamagePerSourceToControllerAndCreaturesEffect;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.RedirectPlayerDamageToSelfEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectAllDamageToEnchantedCreatureControllerEffect;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.DamagePreventionReplacementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import org.springframework.beans.factory.ObjectProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.CounterType;

@Slf4j
@Component
public class DamagePreventionService {

    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final DamagePreventionReplacementSupport damagePreventionReplacementSupport;
    private final ObjectProvider<DestructionSupport> destructionSupportProvider;
    private final GameLogService gameLogService;
    private final ObjectProvider<PermanentCounterSupport> permanentCounterSupportProvider;

    public DamagePreventionService(GameQueryService gameQueryService,
                                   AmountEvaluationService amountEvaluationService,
                                   DamagePreventionReplacementSupport damagePreventionReplacementSupport,
                                   ObjectProvider<DestructionSupport> destructionSupportProvider,
                                   GameLogService gameLogService,
                                   ObjectProvider<PermanentCounterSupport> permanentCounterSupportProvider) {
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.damagePreventionReplacementSupport = damagePreventionReplacementSupport;
        this.destructionSupportProvider = destructionSupportProvider;
        this.gameLogService = gameLogService;
        this.permanentCounterSupportProvider = permanentCounterSupportProvider;
    }

    /** Applies a one-shot replacement that destroys a target creature instead of dealing damage. */
    public boolean replaceNextDamageToTargetWithDestruction(GameData gameData, Permanent permanent, int damage) {
        if (damage <= 0 || permanent == null
                || !gameData.hasFloatingEffectOnPermanent(permanent.getId(),
                DestroyTargetCreatureInsteadOfNextDamageEffect.class)
                || !gameQueryService.isCreature(gameData, permanent)
                || gameQueryService.findPermanentById(gameData, permanent.getId()) != permanent) {
            return false;
        }

        gameData.useOldestEffectOnPermanent(permanent.getId(), DestroyTargetCreatureInsteadOfNextDamageEffect.class);
        destructionSupportProvider.getObject().tryDestroyAndLog(
                gameData, permanent, "a damage replacement effect");
        return true;
    }

    /** Heals all damage previously marked on a permanent when a positive damage event reaches it. */
    public void applyDamageHealingReplacement(GameData gameData, Permanent permanent, int damage) {
        if (permanent == null || damage <= 0) {
            return;
        }
        if (gameQueryService.hasActiveStaticEffect(gameData, permanent, DamageHealingEffect.class)) {
            permanent.healDamage();
        }
    }

    /** Replaces effect-based destruction by removing one shield counter. */
    public boolean replaceDestructionWithShieldCounter(GameData gameData, Permanent permanent) {
        if (permanent == null || permanent.getCounterCount(CounterType.SHIELD) <= 0) {
            return false;
        }
        permanent.setCounterCount(CounterType.SHIELD,
                permanent.getCounterCount(CounterType.SHIELD) - 1);
        gameData.reportCountersRemoved(permanent);
        return true;
    }

    /**
     * The replacement and prevention effects that can apply to damage dealt to a permanent; the CR 616.1 ordering
     * offers each one that applies to the permanent's controller as an option. A replacement applies even to damage
     * that can't be prevented, and so does a prevention whose other instructions don't depend on the damage prevented.
     */
    public List<CreatureDamageStep> creatureDamageSteps() {
        List<CreatureDamageStep> steps = creatureDamageSteps;
        if (steps == null) {
            steps = buildCreatureDamageSteps();
            creatureDamageSteps = steps;
        }
        return steps;
    }

    private volatile List<CreatureDamageStep> creatureDamageSteps;

    private CreatureDamageStep step(String family, String label, ReplacementOption.Kind kind, boolean pure,
                                    CreatureDamageStep.Applies applies, CreatureDamageStep.Apply apply) {
        return new CreatureDamageStep(family, label, kind, pure, applies, apply);
    }

    private CreatureDamageStep preventAll(String family, String label, CreatureDamageStep.Applies applies) {
        return step(family, label, ReplacementOption.Kind.PREVENTION, true, applies, (gameData, context, damage) -> 0);
    }

    /** Whether nothing stops this damage from being prevented (CR 615.12). */
    private boolean preventable(GameData gameData, CreatureDamageStep.Context context) {
        return !isDamageUnpreventable(gameData, context)
                && gameQueryService.isDamagePreventable(gameData, context.combatDamage());
    }

    private boolean isDamageUnpreventable(GameData gameData, CreatureDamageStep.Context context) {
        return gameData.damageCantBePreventedOrRedirected(context.permanent().getId())
                || !gameQueryService.isDamagePreventable(gameData)
                || (context.damageSource() != null && gameQueryService.damageCantBePreventedFromSource(
                gameData, context.damageSource(), context.combatDamage()));
    }

    private UUID controllerOf(GameData gameData, Permanent permanent) {
        return gameQueryService.findPermanentController(gameData, permanent.getId());
    }

    /** The static ability of this type the damaged permanent has, or {@code null}. */
    private <T extends CardEffect> T replacingEffect(GameData gameData, CreatureDamageStep.Context context,
                                                     Class<T> type) {
        return gameQueryService.getActiveStaticEffects(gameData, context.permanent()).stream()
                .filter(type::isInstance).map(type::cast).findFirst().orElse(null);
    }

    private List<CreatureDamageStep> buildCreatureDamageSteps() {
        ReplacementOption.Kind replacement = ReplacementOption.Kind.REPLACEMENT;
        ReplacementOption.Kind prevention = ReplacementOption.Kind.PREVENTION;
        List<CreatureDamageStep> steps = new ArrayList<>();
        steps.add(new CreatureDamageStep("DestructionShield", "Destroy it instead", replacement, false,
                (gd, c, damage) -> damage > 0 && gd.hasFloatingEffectOnPermanent(c.permanent().getId(),
                        DestroyTargetCreatureInsteadOfNextDamageEffect.class)
                        && gameQueryService.isCreature(gd, c.permanent())
                        && gameQueryService.findPermanentById(gd, c.permanent().getId()) == c.permanent(),
                (gd, c, damage) -> replaceNextDamageToTargetWithDestruction(gd, c.permanent(), damage) ? 0 : damage,
                (gd, c, damage) -> DepartureIntent.destroy(c.permanent().getId(), false)));
        steps.add(step("ControlledCreaturesReduction", "Reduce the damage to your creature", replacement, true,
                (gd, c, damage) -> damage > 0 && gameQueryService.isCreature(gd, c.permanent())
                        && applyControlledCreaturesDamageReduction(gd, c.permanent(), damage) < damage,
                (gd, c, damage) -> applyControlledCreaturesDamageReduction(gd, c.permanent(), damage)));
        steps.add(step("DamagePutsCounters", "Put that many counters on it instead", replacement, false,
                (gd, c, damage) -> damage > 0 && replacingEffect(gd, c, DamagePutsCountersInsteadEffect.class) != null,
                (gd, c, damage) -> {
                    permanentCounterSupportProvider.getObject().placeCounterOnPermanentForPlayer(gd, null, c.permanent(),
                            replacingEffect(gd, c, DamagePutsCountersInsteadEffect.class).counterType(), damage,
                            controllerOf(gd, c.permanent()));
                    return 0;
                }));
        steps.add(step("DamageRemovesCounters", "Remove that many counters from it instead", replacement, false,
                (gd, c, damage) -> damage > 0 && replacingEffect(gd, c, DamageRemovesCountersInsteadEffect.class) != null,
                (gd, c, damage) -> {
                    permanentCounterSupportProvider.getObject().removeCounterFromPermanent(gd, c.permanent(),
                            replacingEffect(gd, c, DamageRemovesCountersInsteadEffect.class).counterType(), damage);
                    return 0;
                }));
        steps.add(step("ShieldCounter", "Remove a shield counter to prevent the damage", prevention, false,
                (gd, c, damage) -> damage > 0 && c.permanent().getCounterCount(CounterType.SHIELD) > 0,
                (gd, c, damage) -> {
                    boolean preventable = preventable(gd, c);
                    consumeShieldCounter(gd, c.permanent());
                    return preventable ? 0 : damage;
                }));
        steps.add(new CreatureDamageStep("RemoveCountersOrSacrifice", "Remove counters from it, or sacrifice it, instead",
                replacement, false,
                (gd, c, damage) -> damagePreventionReplacementSupport.removesCountersOrSacrificesForDamage(
                        gd, c.permanent(), damage),
                (gd, c, damage) -> damagePreventionReplacementSupport
                        .applyDamageToPermanentByRemovingCountersOrSacrificing(gd, c.permanent(), damage) ? 0 : damage,
                (gd, c, damage) -> damagePreventionReplacementSupport.sacrificesForDamage(
                        gd, c.permanent(), damage) ? DepartureIntent.sacrifice(c.permanent().getId()) : null));
        steps.add(step("ControllerAndCreaturesPerSource", "Prevent some of the damage from this source", prevention,
                true,
                (gd, c, damage) -> preventable(gd, c) && gameQueryService.isCreature(gd, c.permanent())
                        && controllerAndCreaturesPerSourcePrevention(gd, controllerOf(gd, c.permanent()),
                        damage, c.combatDamage(), c.damageSource(), c.permanent()) > 0,
                (gd, c, damage) -> damage - controllerAndCreaturesPerSourcePrevention(gd,
                        controllerOf(gd, c.permanent()), damage, c.combatDamage(), c.damageSource(), c.permanent())));
        steps.add(preventAll("Hope", "Hope: prevent damage to the attacking creature",
                (gd, c, damage) -> preventable(gd, c) && c.permanent().isAttacking()
                        && gameQueryService.hasKeyword(gd, c.permanent(), Keyword.HOPE)));
        return List.copyOf(steps);
    }

    public boolean consumeShieldCounter(GameData gameData, Permanent permanent) {
        int shields = permanent.getCounterCount(CounterType.SHIELD);
        if (shields <= 0) {
            return false;
        }
        permanent.setCounterCount(CounterType.SHIELD, shields - 1);
        gameData.reportCountersRemoved(permanent);
        gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), " loses a shield counter."));
        log.info("Game {} - {} loses a shield counter", gameData.id, permanent.getCard().getName());
        return true;
    }

    /**
     * Applies replacement effects that reduce damage to creatures controlled by a player. These
     * effects are replacements rather than prevention, so they still apply when damage cannot be
     * prevented.
     */
    private int applyControlledCreaturesDamageReduction(GameData gameData, Permanent creature, int damage) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        if (controllerId == null || damage <= 0) return damage;

        // The active static abilities only: a face-down source or one that lost its abilities has none (CR 613.1f,
        // 708.2a).
        long totalReduction = 0;
        for (GameQueryService.ActiveStaticEffect<ControlledCreaturesDamageReductionEffect> active
                : gameQueryService.activeStaticEffects(gameData, controllerId,
                ControlledCreaturesDamageReductionEffect.class)) {
            totalReduction += active.effect().amount();
            if (totalReduction >= damage) return 0;
        }
        return (int) (damage - totalReduction);
    }

    /**
     * Applies Cover of Winter's "if a creature would deal combat damage to you and/or one or more creatures you
     * control, prevent X of that damage" to a player's damage and to damage to that player's creatures. Conditional
     * static effects are resolved against their carrying permanent, so live conditions are evaluated at damage time.
     */
    private int applyControllerAndCreaturesFixedPerSourceDamagePrevention(
            GameData gameData, UUID controllerId, int damage, boolean combatDamage, Permanent damageSource,
            Permanent protectedCreature) {
        if (controllerId == null || damage <= 0) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;

        int reduction = 0;
        boolean sourceIsCreature = damageSource != null && gameQueryService.isCreature(gameData, damageSource);
        for (Permanent source : battlefield) {
            for (CardEffect effect : gameQueryService.getActiveStaticEffects(gameData, source, controllerId)) {
                if (effect instanceof PreventXDamagePerSourceToControllerAndCreaturesEffect prevention
                        && (!prevention.combatOnly() || combatDamage)
                        && (!prevention.creatureSourcesOnly() || sourceIsCreature)) {
                    reduction += amountEvaluationService.evaluate(gameData, prevention.amount(),
                            AmountContext.forStaticEffect(source, controllerId));
                }
            }
        }
        return Math.min(damage, reduction);
    }

    private int sharedCombatPreventionAmount(GameData gameData, UUID damageSourceId,
                                              UUID preventionSourceId, UUID recipientId,
                                              int defaultAmount, boolean combatDamage) {
        if (!combatDamage || damageSourceId == null) return defaultAmount;
        var sourceAllocations = gameData.combatRecords.sharedPreventionAllocations.get(damageSourceId);
        if (sourceAllocations == null || !sourceAllocations.containsKey(preventionSourceId)) return defaultAmount;
        return sourceAllocations.get(preventionSourceId).getOrDefault(recipientId, 0);
    }

    private int evaluatePerSourceControllerAndCreaturesDamagePrevention(
            GameData gameData, UUID controllerId, int damage, boolean combatDamage, Permanent damageSource,
            Permanent protectedCreature) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;

        int reduction = 0;
        for (Permanent source : battlefield) {
            for (CardEffect effect : gameQueryService.getActiveStaticEffects(gameData, source, controllerId)) {
                if (effect instanceof PreventXDamagePerSourceToControllerAndCreaturesEffect prevention
                        && (!prevention.combatOnly() || combatDamage)
                        && (!prevention.creatureSourcesOnly() || gameQueryService.isCreature(gameData, damageSource))) {
                    int amount = amountEvaluationService.evaluate(gameData, prevention.amount(),
                            AmountContext.forStaticEffect(source, controllerId));
                    UUID recipientId = protectedCreature == null ? controllerId : protectedCreature.getId();
                    reduction += sharedCombatPreventionAmount(gameData, damageSource.getId(), source.getId(),
                            recipientId, amount, combatDamage);
                }
            }
        }
        return Math.min(damage, reduction);
    }

    /**
     * Tells the game that {@code amount} damage that would have been dealt to {@code playerId} was prevented, which
     * "whenever damage that would be dealt to you is prevented" sees whatever effect prevented it (Selfless Squire's
     * ruling). The damage pools send it for each prevention option; an effect that prevents outside them, or a
     * replacement option whose instruction is to prevent the damage, sends it itself.
     */
    public void notifyControllerDamagePrevented(GameData gameData, UUID playerId, int amount) {
        if (amount > 0) {
            com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.PreventedToPlayer prevented =
                    new com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.PreventedToPlayer(playerId, amount);
            gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(prevented));
        }
    }

    /**
     * Consumes damage redirect shields for the given player. Prevented damage is tracked
     * in {@link GameData#pendingRedirectDamage} for the caller to deal after damage processing.
     * Returns the remaining damage after redirect shield prevention.
     */

    public boolean isUnblockedCreatureSource(GameData gameData, UUID sourcePermanentId) {
        if (sourcePermanentId == null || gameData.currentStep == null
                || gameData.currentStep.isBeforeBlockersDeclared()) return false;
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        return source != null
                && gameQueryService.isCreature(gameData, source)
                && source.isAttacking()
                && !source.isBlockedWithoutBlockers()
                && !gameQueryService.isBlockedByAnyCreature(gameData, source);
    }

    /**
     * Battletide Alchemist-style prevention: "If a source would deal damage to a player, you may prevent
     * X of that damage, where X is the number of Clerics you control." Modeled on the controller of the
     * permanent (the "you may" choice would never prevent damage dealt to an opponent). Prevents up to
     * X = (Clerics that player controls) from each source, multiplied by the number of Battletide-style
     * permanents they control (each is a separate "you may prevent X"). Returns the amount prevented
     * (the caller subtracts it); 0 when damage can't be prevented or no such permanent is present.
     */
    /** Active optional-prevention sources for one player's impending damage. */
    public List<UUID> clericPreventionSources(GameData gameData) {
        List<UUID> result = new ArrayList<>();
        gameData.forEachPermanent((controller, permanent) -> {
            if (gameQueryService.hasActiveStaticEffectIncludingGranted(gameData, permanent,
                    PreventDamageToControllerPerClericEffect.class)
                    && clericPreventionAmount(gameData, controller) > 0) result.add(permanent.getId());
        });
        return result;
    }

    /** The number of Clerics currently controlled by the player making the choice. */
    public int clericPreventionAmount(GameData gameData, UUID controllerId) {
        return (int) gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent)
                        && gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.CLERIC)).count();
    }

    /** Queues one independent optional prevention while preserving the actual damage source. */
    public boolean queueClericPreventionChoice(GameData gameData, StackEntry entry, UUID playerId,
                                               int damage, boolean combat, List<UUID> alchemistIds) {
        if (damage <= 0 || !gameQueryService.isDamagePreventable(gameData, combat)) return false;
        Permanent damageSource = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (damageSource == null) damageSource = entry.getSourcePermanentSnapshot();
        UUID sourceControllerId = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentController(gameData, entry.getSourcePermanentId());
        if (sourceControllerId == null) sourceControllerId = entry.getDamageSourceControllerId();
        if (sourceControllerId == null) sourceControllerId = entry.getControllerId();
        if (damageSource != null && gameQueryService.damageCantBePreventedFromSource(gameData, damageSource, combat)) return false;
        for (int index = 0; index < alchemistIds.size(); index++) {
            Permanent alchemist = gameQueryService.findPermanentById(gameData, alchemistIds.get(index));
            if (alchemist == null || !gameQueryService.hasActiveStaticEffectIncludingGranted(gameData,
                    alchemist, PreventDamageToControllerPerClericEffect.class)) continue;
            UUID controller = gameQueryService.findPermanentController(gameData, alchemist.getId());
            if (controller == null || clericPreventionAmount(gameData, controller) == 0) continue;
            gameData.pendingMayAbilities.addFirst(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                    entry.getEffectiveDamageSourceCard(), controller, List.of(new PreventDamageToControllerPerClericEffect(
                    playerId, alchemist.getId(), alchemistIds.subList(index + 1, alchemistIds.size()),
                    combat, entry.getEntryType(), gameData.unpreventableDamageInProgress)),
                    GameText.plain("Prevent up to " + clericPreventionAmount(gameData, controller) + " damage to "
                            + gameData.playerIdToName.get(playerId) + "?"), playerId, null,
                    entry.getSourcePermanentId(), 0, 0, null, null, null,
                    damageSource == null ? null : new Permanent(damageSource), sourceControllerId, null, damage));
            return true;
        }
        return false;
    }

    /** Fixed per-source prevention covering a player and their creatures, for damage to the player. */
    public int applyControllerAndCreaturesFixedPerSourceDamagePrevention(GameData gameData, UUID playerId,
                                                                          int damage) {
        return applyControllerAndCreaturesFixedPerSourceDamagePrevention(
                gameData, playerId, damage, false, null, null);
    }

    /**
     * Whether damage can still be redirected to {@code destinationId}: a player in the game, or a
     * permanent on the battlefield that is still a battle, creature or planeswalker. Otherwise the
     * redirection effect does nothing (CR 614.9) and the damage stays with its original recipient.
     */
    public boolean isRedirectDestination(GameData gameData, UUID destinationId) {
        if (destinationId == null) return false;
        if (gameData.playerIds.contains(destinationId)) return true;
        Permanent permanent = gameQueryService.findPermanentById(gameData, destinationId);
        return permanent != null && (gameQueryService.isCreature(gameData, permanent)
                || gameQueryService.isPlaneswalker(gameData, permanent)
                || permanent.getCard().hasType(CardType.BATTLE));
    }

    /**
     * The permanents (Palisade Giant) that absorb damage dealt to another permanent of their controller. One that is no
     * longer a battle, creature or planeswalker absorbs none (CR 614.9).
     */
    public List<Permanent> staticPermanentDamageRedirectSources(GameData gameData, UUID protectedPlayerId,
                                                               UUID damagedPermanentId) {
        if (protectedPlayerId == null || damagedPermanentId == null) return List.of();
        return gameData.playerBattlefields.getOrDefault(protectedPlayerId, List.of()).stream()
                .filter(permanent -> !permanent.getId().equals(damagedPermanentId)
                        && gameQueryService.getActiveStaticEffects(gameData, permanent).stream()
                        .anyMatch(effect -> effect instanceof RedirectPlayerDamageToSelfEffect redirect
                                && redirect.includeOtherPermanents())
                        && !gameQueryService.hasLostAllAbilities(gameData, permanent)
                        && isRedirectDestination(gameData, permanent.getId()))
                .toList();
    }

    /**
     * The permanents that would be dealt damage {@code playerId} would be dealt by this source
     * instead, each its own redirection effect for the player to order (CR 616.1): an enchanted
     * creature whose Aura takes its controller's damage, a permanent whose static ability takes
     * that player's damage ("dealt to this creature instead", Palisade Giant, Veteran Bodyguard,
     * Weathered Bodyguards), and the source of such an ability floated on the player this turn
     * (Kjeldoran Royal Guard). A destination that can no longer be dealt the damage is left out
     * (CR 614.9).
     */
    public List<Permanent> playerDamageAbsorbers(GameData gameData, UUID playerId, StackEntry sourceEntry,
                                                 Card sourceCard, UUID sourcePermanentId, boolean combat) {
        if (playerId == null) return List.of();
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        Set<Permanent> absorbers = new LinkedHashSet<>();
        absorbers.addAll(gameQueryService.findEnchantedCreaturesByAuraEffect(
                gameData, playerId, effect -> effect instanceof RedirectPlayerDamageToSelfEffect redirect
                        && redirect.subject() instanceof PermanentSubject.Attached));
        for (FloatingContinuousEffect fe : gameData.floatingEffectsOnPlayer(playerId,
                RedirectPlayerDamageToSelfEffect.class)) {
            Permanent floatSource = fe.sourcePermanentId() == null
                    ? null : gameQueryService.findPermanentById(gameData, fe.sourcePermanentId());
            if (floatSource != null && redirectsToSource(gameData, (RedirectPlayerDamageToSelfEffect) fe.effect(),
                    floatSource, sourceEntry, sourceCard, sourcePermanent, sourcePermanentId, combat)) {
                absorbers.add(floatSource);
            }
        }
        for (GameQueryService.ActiveStaticEffect<RedirectPlayerDamageToSelfEffect> active
                : gameQueryService.activeStaticEffects(gameData, playerId, RedirectPlayerDamageToSelfEffect.class)) {
            Permanent permanent = active.source();
            if (gameQueryService.hasLostAllAbilities(gameData, permanent)) continue;
            if (redirectsToSource(gameData, active.effect(), permanent, sourceEntry, sourceCard, sourcePermanent,
                    sourcePermanentId, combat)) {
                absorbers.add(permanent);
            }
        }
        absorbers.removeIf(absorber -> !isRedirectDestination(gameData, absorber.getId()));
        return List.copyOf(absorbers);
    }

    /**
     * Whether {@code redirect}, a "dealt to this creature instead" redirection whose creature is {@code absorber},
     * applies to this damage: untapped when it needs that, combat damage when it is combat-only, from an unblocked
     * attacking creature when it is limited to those (a blocked trampler is not unblocked), and from a matching source.
     */
    private boolean redirectsToSource(GameData gameData, RedirectPlayerDamageToSelfEffect redirect, Permanent absorber,
                                      StackEntry sourceEntry, Card sourceCard, Permanent sourcePermanent,
                                      UUID sourcePermanentId, boolean combat) {
        return redirect.subject() instanceof PermanentSubject.Source
                && !(redirect.requiresUntapped() && absorber.isTapped())
                && (!redirect.combatOnly() || combat)
                && (!redirect.onlyFromUnblockedCreatures() || gameQueryService.isCreature(gameData, absorber)
                && isUnblockedCreatureSource(gameData, sourcePermanentId))
                && gameQueryService.matchesDamageSourcePredicate(
                gameData, sourceEntry, sourceCard, sourcePermanent, redirect.sourcePredicate());
    }

    /** Whether Treacherous Link sends damage dealt to {@code target} to its controller. */
    public boolean hasEnchantedCreatureDamageRedirectToController(GameData gameData, Permanent target) {
        return target != null && gameQueryService.isCreature(gameData, target)
                && gameQueryService.hasAuraWithEffect(gameData, target, RedirectAllDamageToEnchantedCreatureControllerEffect.class)
                && gameQueryService.findPermanentController(gameData, target.getId()) != null;
    }

    /** Fixed per-source prevention covering a player and their creatures, for damage from {@code damageSource}. */
    public int applyControllerAndCreaturesFixedPerSourceDamagePrevention(GameData gameData, UUID playerId,
                                                                          int damage, boolean combatDamage,
                                                                          Permanent damageSource) {
        return applyControllerAndCreaturesFixedPerSourceDamagePrevention(
                gameData, playerId, damage, combatDamage, damageSource, null);
    }

    /**
     * Cover of Winter's prevention for its controller or a creature they control, counting a player's division of
     * the shared prevention among a source's simultaneous combat recipients.
     */
    public int controllerAndCreaturesPerSourcePrevention(GameData gameData, UUID controllerId, int damage,
                                                         boolean combatDamage, Permanent damageSource,
                                                         Permanent protectedCreature) {
        if (combatDamage && damageSource != null) {
            return evaluatePerSourceControllerAndCreaturesDamagePrevention(
                    gameData, controllerId, damage, true, damageSource, protectedCreature);
        }
        return applyControllerAndCreaturesFixedPerSourceDamagePrevention(
                gameData, controllerId, damage, combatDamage, damageSource, protectedCreature);
    }
}
