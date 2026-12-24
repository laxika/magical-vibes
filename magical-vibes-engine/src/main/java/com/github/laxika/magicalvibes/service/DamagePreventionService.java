package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.effect.DamagePutsCountersInsteadEffect;
import com.github.laxika.magicalvibes.model.effect.DamageRemovesCountersInsteadEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectAllCreatureDamageToControllerEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CombatDamageState;
import com.github.laxika.magicalvibes.model.CreatureDamageRedirectShield;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetCreatureInsteadOfNextDamageEffect;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PlayerNextDamageRedirectShield;
import com.github.laxika.magicalvibes.model.SourceKeyedRedirectShield;
import com.github.laxika.magicalvibes.model.SourceDamageRedirectShield;
import com.github.laxika.magicalvibes.model.SourcePermanentAndControllerNextDamageRedirectShield;
import com.github.laxika.magicalvibes.model.TurnDamageRedirectToCreatureShield;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageHealingEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesDamageReductionEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToControllerPerClericEffect;
import com.github.laxika.magicalvibes.model.effect.PreventXDamagePerSourceToControllerAndCreaturesEffect;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.RedirectPlayerDamageToSelfEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectAllDamageToEnchantedCreatureControllerEffect;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.DamagePreventionReplacementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import org.springframework.beans.factory.ObjectProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.CounterType;

@Slf4j
@Component
public class DamagePreventionService {

    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final DamagePreventionReplacementSupport damagePreventionReplacementSupport;
    private final ObjectProvider<DestructionSupport> destructionSupportProvider;
    private final GameLogService gameLogService;
    private final ObjectProvider<PermanentCounterSupport> permanentCounterSupportProvider;

    public DamagePreventionService(GameQueryService gameQueryService,
                                   PredicateEvaluationService predicateEvaluationService,
                                   AmountEvaluationService amountEvaluationService,
                                   DamagePreventionReplacementSupport damagePreventionReplacementSupport,
                                   ObjectProvider<DestructionSupport> destructionSupportProvider,
                                   GameLogService gameLogService,
                                   ObjectProvider<PermanentCounterSupport> permanentCounterSupportProvider) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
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

    private CombatDamageState activeCombatDamageState(GameData gameData) {
        return gameData.combatDamageStateInProgress != null
                ? gameData.combatDamageStateInProgress : gameData.pendingCombatDamageState;
    }

    /**
     * The {@link SourceKeyedRedirectShield}s that would redirect this damage from {@code sourceId} now, as their
     * instances: one option each, so the affected player chooses among them (CR 616.1). A floating shield is its
     * floating effect's id; a permanent's static ability holding one ({@link SourceKeyedRedirectShield#ofSpellDamageToYou})
     * applies while the permanent is on the battlefield and has the ability (CR 604.2), to whatever it reads as the
     * damage would be dealt (CR 611.3a), and is never used up. A spell's shield covers the permanent it became
     * (CR 609.7a), not a later cast of its card. A shield does nothing while its destination is no longer a player in
     * the game or a creature, planeswalker or battle (CR 614.9). A one-shot shield the same damage event already used
     * still applies to the rest of that event's damage: all of a combat damage step's damage (CR 510.2), or all the
     * damage one resolution deals at once.
     *
     * @param sourceControllerId  the source's controller, the destination of a shield that names none
     * @param recipientPermanentId the damaged permanent, or {@code null} for damage to {@code recipientPlayerId}
     * @param spell               the spell dealing the damage as itself ({@link #spellDealingDamage}), judged by a
     *                            shield keyed by a spell quality; {@code null} for any other source
     */
    public List<String> applicableSourceKeyedRedirects(GameData gameData, UUID sourceId, UUID sourceControllerId,
                                                       UUID recipientPlayerId, UUID recipientPermanentId,
                                                       boolean combat, Card spell) {
        if (sourceId == null) return List.of();
        List<String> instances = new ArrayList<>();
        for (KeyedRedirect redirect : sourceKeyedRedirects(gameData, combat)) {
            if (sourceKeyedRedirectApplies(gameData, redirect, sourceId, sourceControllerId, recipientPlayerId,
                    recipientPermanentId, combat, spell) && !instances.contains(redirect.instance())) {
                instances.add(redirect.instance());
            }
        }
        return instances;
    }

    /** Where the {@link SourceKeyedRedirectShield} {@code instance} would send the damage, or {@code null}. */
    public UUID sourceKeyedRedirectDestination(GameData gameData, String instance, UUID sourceControllerId,
                                               boolean combat) {
        KeyedRedirect redirect = sourceKeyedRedirect(gameData, instance, combat);
        return redirect == null ? null : destination(redirect.shield(), sourceControllerId);
    }

    /**
     * Applies the {@link SourceKeyedRedirectShield} {@code instance}: queues the damage in
     * {@link GameData#pendingSourceRedirectDamage} for its destination, dealt by the same source (CR 614.9), and uses a
     * one-shot shield up. A one-shot shield whose destination is the damage's own recipient is used up without moving
     * the damage. Returns the damage left with the original recipient.
     */
    public int applySourceKeyedRedirect(GameData gameData, String instance, UUID sourceId, UUID sourceControllerId,
                                        UUID recipientPlayerId, UUID recipientPermanentId, int damage,
                                        boolean combat) {
        KeyedRedirect redirect = sourceKeyedRedirect(gameData, instance, combat);
        if (redirect == null || damage <= 0) {
            return damage;
        }
        SourceKeyedRedirectShield shield = redirect.shield();
        UUID destinationId = destination(shield, sourceControllerId);
        if (destinationId == null) {
            return damage;
        }
        FloatingContinuousEffect fe = redirect.floating();
        if (!shield.allThisTurn() && fe != null
                && gameData.shieldEffects(SourceKeyedRedirectShield.class).contains(fe)) {
            gameData.endFloatingEffect(fe);
            List<FloatingContinuousEffect> used = usedInThisEvent(gameData, combat);
            if (used != null) {
                used.add(fe);
            }
        }
        if (destinationId.equals(recipientPermanentId)
                || recipientPermanentId == null && destinationId.equals(recipientPlayerId)) {
            return damage;
        }
        gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                recipientPlayerId, sourceId, damage, destinationId));
        return 0;
    }

    private boolean sourceKeyedRedirectApplies(GameData gameData, KeyedRedirect redirect, UUID sourceId,
                                               UUID sourceControllerId, UUID recipientPlayerId,
                                               UUID recipientPermanentId, boolean combat, Card spell) {
        SourceKeyedRedirectShield shield = redirect.shield();
        UUID filterSourceCardId = redirect.holder() == null ? null : redirect.holder().getCard().getId();
        boolean sourceMatches = shield.spellFilter() != null
                ? spell != null && predicateEvaluationService.matchesCardPredicate(spell, shield.spellFilter(),
                        filterSourceCardId, gameData, sourceControllerId)
                : chosenSourceMatches(gameData, shield.sourceId(), sourceId)
                        && (shield.sourceStay() < 0
                        || shield.sourceStay() == gameData.graveyardEntryVersion(shield.sourceId()));
        if (!sourceMatches || shield.combatOnly() && !combat) {
            return false;
        }
        if (shield.protectedPlayerIds() != null && (recipientPermanentId != null
                || !shield.protectedPlayerIds().contains(recipientPlayerId))) {
            return false;
        }
        if (shield.protectedPermanentId() != null && !shield.protectedPermanentId().equals(recipientPermanentId)) {
            return false;
        }
        UUID destinationId = destination(shield, sourceControllerId);
        if (!isRedirectDestination(gameData, destinationId)) {
            return false;
        }
        boolean toItsRecipient = destinationId.equals(recipientPermanentId)
                || recipientPermanentId == null && destinationId.equals(recipientPlayerId);
        return !(toItsRecipient && shield.allThisTurn());
    }

    private static UUID destination(SourceKeyedRedirectShield shield, UUID sourceControllerId) {
        return shield.destinationId() != null ? shield.destinationId() : sourceControllerId;
    }

    /**
     * A {@link SourceKeyedRedirectShield} in force: a floating one ({@code floating}, its instance the floating effect's
     * id), or one a battlefield permanent's static ability holds ({@code holder}, its instance the permanent's id and
     * the ability's place among that permanent's shields), bound to the permanent's controller.
     */
    private record KeyedRedirect(String instance, SourceKeyedRedirectShield shield,
                                 FloatingContinuousEffect floating, Permanent holder) {
    }

    /** The live floating shields, then those the damage event in progress already used, then the static ones. */
    private List<KeyedRedirect> sourceKeyedRedirects(GameData gameData, boolean combat) {
        List<FloatingContinuousEffect> floating =
                new ArrayList<>(gameData.shieldEffects(SourceKeyedRedirectShield.class));
        List<FloatingContinuousEffect> used = usedInThisEvent(gameData, combat);
        if (used != null) {
            floating.addAll(used);
        }
        List<KeyedRedirect> redirects = new ArrayList<>();
        for (FloatingContinuousEffect fe : floating) {
            redirects.add(new KeyedRedirect(fe.id().toString(), (SourceKeyedRedirectShield) fe.effect(), fe, null));
        }
        Map<UUID, Integer> places = new HashMap<>();
        for (GameQueryService.ActiveStaticEffect<SourceKeyedRedirectShield> active
                : gameQueryService.activeStaticEffects(gameData, SourceKeyedRedirectShield.class)) {
            int place = places.merge(active.source().getId(), 1, Integer::sum);
            redirects.add(new KeyedRedirect(active.source().getId() + "#" + place,
                    active.effect().forHolderControlledBy(active.controllerId()), null, active.source()));
        }
        return redirects;
    }

    private KeyedRedirect sourceKeyedRedirect(GameData gameData, String instance, boolean combat) {
        return sourceKeyedRedirects(gameData, combat).stream()
                .filter(redirect -> redirect.instance().equals(instance))
                .findFirst().orElse(null);
    }

    /**
     * The one-shot shields the damage event in progress used: the combat damage step's, or the open simultaneous
     * damage event's; {@code null} when the damage is an event of its own.
     */
    private List<FloatingContinuousEffect> usedInThisEvent(GameData gameData, boolean combat) {
        if (combat) {
            CombatDamageState combatState = activeCombatDamageState(gameData);
            return combatState == null ? null : combatState.usedSourceKeyedRedirects;
        }
        return gameData.pendingSimultaneousDamage.isEmpty() ? null : gameData.sourceRedirectShieldsUsedInOpenEvent;
    }

    /**
     * The spell dealing damage as itself for {@code entry}: an instant or sorcery spell, or the continuation of one that
     * still deals its damage as it resolves; {@code null} for an ability's or a permanent's damage.
     */
    public Card spellDealingDamage(StackEntry entry) {
        if (entry == null || entry.getSourcePermanentId() != null
                || entry.getEntryType() != StackEntryType.INSTANT_SPELL
                && entry.getEntryType() != StackEntryType.SORCERY_SPELL && !entry.isSpellDamageContinuation()) {
            return null;
        }
        return entry.getEffectiveDamageSourceCard();
    }

    /**
     * Checks source-specific damage redirect shields (e.g. Harm's Way) for damage dealt to a player
     * or permanents they control. This is a redirection effect (replacement), NOT a prevention effect,
     * so it applies even when damage can't be prevented (e.g. Leyline of Punishment).
     * If a matching shield is found, consumes up to the shield's remaining amount, stores
     * the redirect damage in {@link GameData#pendingSourceRedirectDamage}, and returns the remaining damage.
     *
     * @param protectedPlayerId the player (or permanent's controller) receiving damage
     * @param sourcePermanentId the permanent dealing the damage
     * @param damage            the raw damage amount
     * @return the remaining damage after redirection
     */
    public int applySourceRedirectShields(GameData gameData, UUID protectedPlayerId, UUID sourcePermanentId, int damage) {
        return applySourceRedirectShields(gameData, protectedPlayerId, sourcePermanentId, damage, null);
    }

    /**
     * As {@link #applySourceRedirectShields(GameData, UUID, UUID, int)}, for damage dealt to
     * {@code recipientPermanent} (a permanent {@code protectedPlayerId} controls), or to the player when it is
     * {@code null}. A shield limited to some of the player's permanents (Shining Shoal's "creatures you control")
     * covers only those, judged as the damage would be dealt.
     */
    public int applySourceRedirectShields(GameData gameData, UUID protectedPlayerId, UUID sourcePermanentId, int damage,
                                          Permanent recipientPermanent) {
        // No isDamagePreventable check — this is redirection (replacement), not prevention
        if (damage <= 0 || sourcePermanentId == null || !gameData.hasShields(SourceDamageRedirectShield.class)) return damage;

        int remaining = damage;
        for (FloatingContinuousEffect fe : gameData.shieldEffects(SourceDamageRedirectShield.class)) {
            if (remaining <= 0) break;
            SourceDamageRedirectShield shield = (SourceDamageRedirectShield) fe.effect();
            if (!sourceRedirectShieldCovers(gameData, shield, protectedPlayerId, sourcePermanentId, recipientPermanent))
                continue;

            int prevented = Math.min(shield.remainingAmount(), remaining);
            remaining -= prevented;
            if (prevented < shield.remainingAmount()) {
                gameData.reduceShield(fe, shield.withReducedAmount(prevented));
            } else {
                gameData.endFloatingEffect(fe);
            }

            if (prevented > 0) {
                gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                        protectedPlayerId, sourcePermanentId, prevented, shield.redirectTargetId()));
            }
        }
        return remaining;
    }

    /**
     * Checks creature-specific damage redirect shields (e.g. Oracle's Attendants) for damage dealt to a
     * specific creature by a chosen or any source. This is a redirection (replacement) effect:
     * unlimited shields redirect all matching damage, next-event shields redirect one matching damage
     * event in full, and amount-limited shields redirect only their remaining amount. Reuses
     * {@link GameData#pendingSourceRedirectDamage}
     * so callers deal the redirected damage via their existing {@code processSourceRedirectDamage}.
     *
     * @param protectedPermanentId the creature receiving damage
     * @param sourcePermanentId    the permanent dealing the damage, or {@code null} for a spell or
     *                             ability source
     * @param damage               the raw damage amount
     * @return the remaining damage after redirection (0 if a shield matched)
     */
    public int applyCreatureRedirectShields(GameData gameData, UUID protectedPermanentId, UUID sourcePermanentId, int damage) {
        return applyCreatureRedirectShields(gameData, protectedPermanentId, sourcePermanentId, damage, false);
    }

    /**
     * Checks creature-specific damage redirect shields, optionally restricting them to combat damage.
     */
    public int applyCreatureRedirectShields(GameData gameData, UUID protectedPermanentId, UUID sourcePermanentId,
                                            int damage, boolean combatDamage) {
        return applyCreatureRedirectShields(gameData, protectedPermanentId, sourcePermanentId, damage, combatDamage,
                false);
    }

    private static boolean isAnySourceNextEvent(CreatureDamageRedirectShield shield) {
        return shield.isNextEvent() && shield.damageSourceId() == null;
    }

    /**
     * Applies the creature redirect shields of one kind: the any-source next-event shields when
     * {@code anySourceNextEvent} is set, every other shield otherwise.
     */
    public int applyCreatureRedirectShields(GameData gameData, UUID protectedPermanentId, UUID sourcePermanentId,
                                            int damage, boolean combatDamage, boolean anySourceNextEvent) {
        // No isDamagePreventable check — this is redirection (replacement), not prevention.
        if (damage <= 0 || protectedPermanentId == null
                || !gameData.hasShields(CreatureDamageRedirectShield.class)) return damage;

        int remaining = damage;
        for (FloatingContinuousEffect fe : gameData.shieldEffects(CreatureDamageRedirectShield.class)) {
            if (remaining <= 0) break;
            CreatureDamageRedirectShield shield = (CreatureDamageRedirectShield) fe.effect();
            if (!shield.protectedPermanentId().equals(protectedPermanentId)) continue;
            // Redirecting to the protected creature itself is a no-op; the damage is dealt normally.
            if (protectedPermanentId.equals(shield.redirectTargetId())) continue;
            if (isAnySourceNextEvent(shield) != anySourceNextEvent) continue;
            if (shield.combatOnly() && !combatDamage) continue;
            // A null source matches any source (e.g. Zealous Inquisitor); otherwise it must match exactly.
            if (shield.damageSourceId() != null && !shield.damageSourceId().equals(sourcePermanentId)) continue;
            if (!gameData.playerIds.contains(shield.redirectTargetId())
                    && gameQueryService.findPermanentById(gameData, shield.redirectTargetId()) == null) {
                gameData.endFloatingEffect(fe);
                continue;
            }
            if (!isRedirectDestination(gameData, shield.redirectTargetId())) continue;
            if (shield.isUnlimited() && !gameData.playerIds.contains(shield.redirectTargetId())
                    && !gameQueryService.isCreature(gameData,
                    gameQueryService.findPermanentById(gameData, shield.redirectTargetId()))) {
                continue;
            }

            if (shield.isNextEvent()) {
                // Next-event (Mirrorwood Treefolk): redirect all of this one damage event,
                // then consume the shield.
                gameData.endFloatingEffect(fe);
                gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                        protectedPermanentId, sourcePermanentId, remaining, shield.redirectTargetId()));
                remaining = 0;
            } else if (shield.isUnlimited()) {
                // Unlimited (Oracle's Attendants): redirect all remaining damage; the shield persists.
                gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                        protectedPermanentId, sourcePermanentId, remaining, shield.redirectTargetId()));
                remaining = 0;
            } else {
                // Amount-limited (Zealous Inquisitor): redirect up to the remaining amount, then consume.
                int redirected = Math.min(shield.remainingAmount(), remaining);
                remaining -= redirected;
                if (redirected < shield.remainingAmount()) {
                    gameData.reduceShield(fe, shield.withReducedAmount(redirected));
                } else {
                    gameData.endFloatingEffect(fe);
                }
                if (redirected > 0) {
                    gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                            protectedPermanentId, sourcePermanentId, redirected, shield.redirectTargetId()));
                }
            }
        }
        return remaining;
    }

    /**
     * One instance per distinct amount-limited or next-event creature redirect shield that covers the
     * damage (CR 616.1): each shield is a separate replacement effect the affected creature's controller
     * can order against the others. Shields with identical contents are interchangeable, so they share one
     * instance (offering the same choice twice would be meaningless); the instance also names how many
     * identical shields remain, so it stays distinct once one of them has been consumed. Pass it back to
     * {@link #applyCreatureRedirectShieldInstance}.
     */
    public List<String> creatureRedirectShieldInstances(GameData gameData, UUID protectedPermanentId,
                                                        UUID sourcePermanentId, boolean combatDamage) {
        List<String> instances = new ArrayList<>();
        if (protectedPermanentId == null) return instances;
        List<CreatureDamageRedirectShield> shields = gameData.shields(CreatureDamageRedirectShield.class);
        Set<CreatureDamageRedirectShield> offered = new LinkedHashSet<>();
        for (CreatureDamageRedirectShield shield : shields) {
            if (matchesCreatureRedirectShield(gameData, shield, protectedPermanentId, sourcePermanentId,
                    combatDamage, false) && offered.add(shield)) {
                instances.add(shield + "#" + Collections.frequency(shields, shield));
            }
        }
        return instances;
    }

    /**
     * Applies the single creature redirect shield named by {@code instance} (from
     * {@link #creatureRedirectShieldInstances}) to the damage, consuming or reducing it as its kind
     * requires. Returns the damage left after redirection, which is unchanged when the shield no longer
     * covers the damage.
     */
    public int applyCreatureRedirectShieldInstance(GameData gameData, String instance, UUID protectedPermanentId,
                                                   UUID sourcePermanentId, int damage, boolean combatDamage) {
        if (damage <= 0 || protectedPermanentId == null) return damage;
        List<FloatingContinuousEffect> shieldEffects = gameData.shieldEffects(CreatureDamageRedirectShield.class);
        List<CreatureDamageRedirectShield> shields = shieldEffects.stream()
                .map(fe -> (CreatureDamageRedirectShield) fe.effect()).toList();
        int index = -1;
        String shieldName = instance.substring(0, instance.lastIndexOf('#'));
        for (int i = 0; i < shields.size(); i++) {
            if (shields.get(i).toString().equals(shieldName)) {
                index = i;
                break;
            }
        }
        if (index < 0) return damage;
        CreatureDamageRedirectShield shield = shields.get(index);
        if (!matchesCreatureRedirectShield(gameData, shield, protectedPermanentId, sourcePermanentId,
                combatDamage, false)) {
            return damage;
        }
        if (shield.isUnlimited()) {
            // Unlimited (Oracle's Attendants): redirect all remaining damage; the shield persists.
            gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                    protectedPermanentId, sourcePermanentId, damage, shield.redirectTargetId()));
            return 0;
        }
        FloatingContinuousEffect used = shieldEffects.get(index);
        if (shield.isNextEvent()) {
            // Next-event: redirect all of this one damage event, then consume the shield.
            gameData.endFloatingEffect(used);
            gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                    protectedPermanentId, sourcePermanentId, damage, shield.redirectTargetId()));
            return 0;
        }
        // Amount-limited: redirect up to the remaining amount, then consume or reduce the shield.
        int redirected = Math.min(shield.remainingAmount(), damage);
        if (redirected < shield.remainingAmount()) {
            gameData.reduceShield(used, shield.withReducedAmount(redirected));
        } else {
            gameData.endFloatingEffect(used);
        }
        if (redirected > 0) {
            gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                    protectedPermanentId, sourcePermanentId, redirected, shield.redirectTargetId()));
        }
        return damage - redirected;
    }

    /**
     * Applies Glarecaster's shared one-shot redirect shield to damage dealt to its source permanent.
     */
    public int applySourcePermanentAndControllerNextDamageRedirectToPermanent(
            GameData gameData, UUID protectedPermanentId, UUID sourcePermanentId, int damage) {
        if (damage <= 0 || protectedPermanentId == null
                || !gameData.hasShields(SourcePermanentAndControllerNextDamageRedirectShield.class)) {
            return damage;
        }

        for (FloatingContinuousEffect fe : gameData.shieldEffects(SourcePermanentAndControllerNextDamageRedirectShield.class)) {
            SourcePermanentAndControllerNextDamageRedirectShield shield = (SourcePermanentAndControllerNextDamageRedirectShield) fe.effect();
            if (!protectedPermanentId.equals(shield.protectedPermanentId())
                    || !isRedirectDestination(gameData, shield.redirectTargetId())) continue;
            gameData.endFloatingEffect(fe);
            gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                    protectedPermanentId, sourcePermanentId, damage, shield.redirectTargetId()));
            return 0;
        }
        return damage;
    }

    /**
     * Applies Glarecaster's shared one-shot redirect shield to damage dealt to its controller.
     */
    public int applySourcePermanentAndControllerNextDamageRedirectToPlayer(
            GameData gameData, UUID protectedPlayerId, UUID sourcePermanentId, int damage) {
        if (damage <= 0 || protectedPlayerId == null
                || !gameData.hasShields(SourcePermanentAndControllerNextDamageRedirectShield.class)) {
            return damage;
        }

        for (FloatingContinuousEffect fe : gameData.shieldEffects(SourcePermanentAndControllerNextDamageRedirectShield.class)) {
            SourcePermanentAndControllerNextDamageRedirectShield shield = (SourcePermanentAndControllerNextDamageRedirectShield) fe.effect();
            if (!protectedPlayerId.equals(shield.protectedPlayerId())
                    || !isRedirectDestination(gameData, shield.redirectTargetId())) continue;
            gameData.endFloatingEffect(fe);
            gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                    protectedPlayerId, sourcePermanentId, damage, shield.redirectTargetId()));
            return 0;
        }
        return damage;
    }

    /**
     * Redirects damage that would be dealt to any creature to one active effect controller.
     * The redirected damage is queued so it is dealt through the existing player redirect path.
     */
    public int applyAllCreatureDamageRedirectToController(GameData gameData, Permanent target,
                                                          UUID sourcePermanentId, int damage) {
        if (damage <= 0 || target == null || !gameQueryService.isCreature(gameData, target)
                || !gameData.hasShields(RedirectAllCreatureDamageToControllerEffect.class)) {
            return damage;
        }

        UUID controllerId = gameData.playersWithFloatingEffect(RedirectAllCreatureDamageToControllerEffect.class)
                .stream()
                .filter(gameData.playerIds::contains)
                .findFirst()
                .orElse(null);
        if (controllerId == null) return damage;

        gameData.pendingSourceRedirectDamage.add(
                new SourceDamageRedirectShield(null, sourcePermanentId, damage, controllerId));
        return 0;
    }

    /**
     * Treacherous Link: damage that would be dealt to the enchanted creature is dealt to its
     * current controller instead. The Aura is checked dynamically so the effect follows control
     * changes and stops when the Aura is unattached or ignored.
     */
    public int applyEnchantedCreatureDamageRedirectToController(GameData gameData, Permanent target,
                                                                UUID sourcePermanentId, int damage) {
        if (damage <= 0 || target == null || !gameQueryService.isCreature(gameData, target)
                || !gameQueryService.hasAuraWithEffect(
                gameData, target, RedirectAllDamageToEnchantedCreatureControllerEffect.class)) {
            return damage;
        }

        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        if (controllerId == null) return damage;

        gameData.pendingSourceRedirectDamage.add(
                new SourceDamageRedirectShield(controllerId, sourcePermanentId, damage, controllerId));
        return 0;
    }

    /**
     * Martyrdom: redirect the next N damage this turn dealt to a protected player onto a fixed
     * permanent. Any source, amount-limited, consumed as it absorbs damage. This is a redirection
     * (replacement) effect, so it applies even when damage can't be prevented. The redirect only
     * happens while the destination is still a permanent on the battlefield; otherwise the damage is
     * dealt normally and the shield is left in place. Redirected damage is queued in
     * {@link GameData#pendingSourceRedirectDamage} for the caller's {@code processSourceRedirectDamage}.
     *
     * @param protectedPlayerId the player receiving damage
     * @param damage            the raw damage amount
     * @return the remaining damage after redirection
     */
    public int applyPlayerNextDamageRedirectShields(GameData gameData, UUID protectedPlayerId, int damage) {
        return applyPlayerNextDamageRedirectShields(gameData, protectedPlayerId, null, damage);
    }

    public int applyPlayerNextDamageRedirectShields(GameData gameData, UUID protectedPlayerId,
                                                    UUID sourcePermanentId, int damage) {
        // No isDamagePreventable check — this is redirection (replacement), not prevention.
        if (damage <= 0 || protectedPlayerId == null || !gameData.hasShields(PlayerNextDamageRedirectShield.class)) return damage;

        int remaining = damage;
        for (FloatingContinuousEffect fe : gameData.shieldEffects(PlayerNextDamageRedirectShield.class)) {
            if (remaining <= 0) break;
            PlayerNextDamageRedirectShield shield = (PlayerNextDamageRedirectShield) fe.effect();
            if (!shield.protectedPlayerId().equals(protectedPlayerId)) continue;
            UUID destinationId = shield.redirectTargetPermanentId();
            if (!isRedirectDestination(gameData, destinationId)) continue;

            int redirected = Math.min(shield.remainingAmount(), remaining);
            remaining -= redirected;
            if (redirected < shield.remainingAmount()) {
                gameData.reduceShield(fe, shield.withReducedAmount(redirected));
            } else {
                gameData.endFloatingEffect(fe);
            }
            if (redirected > 0) {
                gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                        protectedPlayerId, sourcePermanentId, redirected, destinationId));
            }
        }
        return remaining;
    }
    /**
     * The positions in the turn-long redirect shields of the shields that would
     * redirect this damage. Each shield is its own replacement effect (CR 616.1), so two Gideon's
     * Sacrifices give the affected player two options. One whose destination is the damaged permanent itself changes
     * nothing, so it is listed only beside another that would move the damage: choosing it keeps the damage there.
     */
    public List<Integer> applicableTurnDamageRedirectToCreatureShields(GameData gameData, UUID protectedPlayerId,
                                                                        UUID damagedPermanentId, UUID damageSourceId,
                                                                        boolean combatDamage) {
        if (protectedPlayerId == null) return List.of();
        List<Integer> applicable = new ArrayList<>();
        List<TurnDamageRedirectToCreatureShield> shields = gameData.shields(TurnDamageRedirectToCreatureShield.class);
        for (int i = 0; i < shields.size(); i++) {
            if (turnDamageRedirectShieldApplies(gameData, shields.get(i), protectedPlayerId, damagedPermanentId,
                    damageSourceId, combatDamage)) {
                applicable.add(i);
            }
        }
        boolean moves = applicable.stream()
                .anyMatch(index -> !shields.get(index).redirectTargetCreatureId().equals(damagedPermanentId));
        return moves ? applicable : List.of();
    }

    /** Redirects the damage through the shield at {@code shieldIndex}; returns the damage left (0). */
    public int applyTurnDamageRedirectToCreatureShield(GameData gameData, int shieldIndex,
                                                       UUID protectedPlayerId, int damage) {
        if (damage <= 0) return damage;
        TurnDamageRedirectToCreatureShield shield = gameData.shields(TurnDamageRedirectToCreatureShield.class).get(shieldIndex);
        gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                protectedPlayerId, null, damage, shield.redirectTargetCreatureId()));
        return 0;
    }

    private boolean turnDamageRedirectShieldApplies(GameData gameData, TurnDamageRedirectToCreatureShield shield,
                                                    UUID protectedPlayerId, UUID damagedPermanentId,
                                                    UUID damageSourceId, boolean combatDamage) {
        if (!shield.protectedPlayerId().equals(protectedPlayerId)) return false;
        if (shield.combatOnly() && !combatDamage) return false;
        if (shield.damageSourceId() != null && !shield.damageSourceId().equals(damageSourceId)) return false;
        if (damagedPermanentId == null) {
            return shield.redirected().coversPlayer() && turnRedirectDestinationHolds(gameData, shield);
        }
        if (!shield.redirected().coversPermanents()) return false;
        if (shield.redirected().creaturesOnly()) {
            Permanent damagedPermanent = gameQueryService.findPermanentById(gameData, damagedPermanentId);
            if (damagedPermanent == null || !gameQueryService.isCreature(gameData, damagedPermanent)) return false;
        }
        return turnRedirectDestinationHolds(gameData, shield);
    }

    /**
     * Whether the destination is still what the redirection names (CR 614.9): a creature on the battlefield (Saving
     * Grace's ruling: not redirected if it isn't a creature then), or for Gideon's Sacrifice's chosen creature or
     * planeswalker, a creature, planeswalker or battle.
     */
    private boolean turnRedirectDestinationHolds(GameData gameData, TurnDamageRedirectToCreatureShield shield) {
        return shield.allowsPlaneswalker()
                ? isRedirectDestination(gameData, shield.redirectTargetCreatureId())
                : isCreatureOnBattlefield(gameData, shield.redirectTargetCreatureId());
    }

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
     * A chosen permanent spell is also the source of damage dealt by the permanent it becomes
     * (CR 609.7a), so a shield keyed to the spell's card id matches that permanent.
     */

    private boolean chosenSourceMatches(GameData gameData, UUID shieldSourceId, UUID sourcePermanentId) {
        if (shieldSourceId.equals(sourcePermanentId)) {
            return true;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        return source != null && shieldSourceId.equals(source.getCard().getId());
    }

    /** Whether a Harm's Way-style shield redirects damage from {@code sourcePermanentId} to this player. */
    public boolean hasSourceRedirectShield(GameData gameData, UUID protectedPlayerId, UUID sourcePermanentId) {
        return hasSourceRedirectShield(gameData, protectedPlayerId, sourcePermanentId, null);
    }

    /**
     * Whether a Harm's Way-style shield redirects damage from {@code sourcePermanentId} to {@code recipientPermanent},
     * a permanent {@code protectedPlayerId} controls, or to the player when it is {@code null}.
     */
    public boolean hasSourceRedirectShield(GameData gameData, UUID protectedPlayerId, UUID sourcePermanentId,
                                           Permanent recipientPermanent) {
        return sourcePermanentId != null && gameData.shields(SourceDamageRedirectShield.class).stream()
                .anyMatch(shield -> sourceRedirectShieldCovers(gameData, shield, protectedPlayerId, sourcePermanentId,
                        recipientPermanent));
    }

    private boolean sourceRedirectShieldCovers(GameData gameData, SourceDamageRedirectShield shield,
                                               UUID protectedPlayerId, UUID sourcePermanentId,
                                               Permanent recipientPermanent) {
        return shield.protectedPlayerId().equals(protectedPlayerId)
                && shield.damageSourceId().equals(sourcePermanentId)
                && (recipientPermanent == null || shield.protectedPermanentFilter() == null
                        || predicateEvaluationService.matchesPermanentPredicate(gameData, recipientPermanent,
                                shield.protectedPermanentFilter()))
                && isRedirectDestination(gameData, shield.redirectTargetId());
    }
    /** Whether Glarecaster's shared shield redirects the next damage to this player. */
    public boolean hasSourcePermanentAndControllerNextDamageRedirectToPlayer(GameData gameData,
                                                                             UUID protectedPlayerId) {
        return protectedPlayerId != null && gameData.shields(SourcePermanentAndControllerNextDamageRedirectShield.class).stream()
                .anyMatch(shield -> protectedPlayerId.equals(shield.protectedPlayerId())
                        && isRedirectDestination(gameData, shield.redirectTargetId()));
    }

    /** Whether Martyrdom-style shields redirect the next damage to this player. */
    public boolean hasPlayerNextDamageRedirectShield(GameData gameData, UUID protectedPlayerId) {
        return protectedPlayerId != null && gameData.shields(PlayerNextDamageRedirectShield.class).stream()
                .anyMatch(shield -> shield.protectedPlayerId().equals(protectedPlayerId)
                        && isRedirectDestination(gameData, shield.redirectTargetPermanentId()));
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

    private boolean isCreatureOnBattlefield(GameData gameData, UUID permanentId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        return permanent != null && gameQueryService.isCreature(gameData, permanent);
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

    /** Deals damage to {@code absorber} instead of the damaged permanent (Palisade Giant). */
    public int applyStaticPermanentDamageRedirectToSelf(GameData gameData, UUID protectedPlayerId, int damage,
                                                        Permanent absorber) {
        if (damage <= 0) return damage;
        gameData.pendingSourceRedirectDamage.add(
                new SourceDamageRedirectShield(protectedPlayerId, null, damage, absorber.getId()));
        return 0;
    }

    /** Whether Treacherous Link sends damage dealt to {@code target} to its controller. */
    public boolean hasEnchantedCreatureDamageRedirectToController(GameData gameData, Permanent target) {
        return target != null && gameQueryService.isCreature(gameData, target)
                && gameQueryService.hasAuraWithEffect(gameData, target, RedirectAllDamageToEnchantedCreatureControllerEffect.class)
                && gameQueryService.findPermanentController(gameData, target.getId()) != null;
    }

    /** Whether Glarecaster's shared shield redirects the next damage dealt to {@code permanentId}. */
    public boolean hasSourcePermanentAndControllerNextDamageRedirectToPermanent(GameData gameData, UUID permanentId) {
        return permanentId != null && gameData.shields(SourcePermanentAndControllerNextDamageRedirectShield.class).stream()
                .anyMatch(shield -> permanentId.equals(shield.protectedPermanentId())
                        && isRedirectDestination(gameData, shield.redirectTargetId()));
    }

    /** Whether Oracle's Attendants-style shields redirect damage from {@code sourceId} to {@code permanentId}. */
    public boolean hasCreatureRedirectShield(GameData gameData, UUID permanentId, UUID sourceId, boolean combatDamage) {
        return hasCreatureRedirectShield(gameData, permanentId, sourceId, combatDamage, false);
    }

    /**
     * Whether a creature redirect shield covers the damage; {@code anySourceNextEvent} selects the
     * next-event shields that match any source (Mirrorwood Treefolk), which redirect the whole damage
     * event rather than one source's part of it, or, when false, every other shield.
     */
    public boolean hasCreatureRedirectShield(GameData gameData, UUID permanentId, UUID sourceId, boolean combatDamage,
                                             boolean anySourceNextEvent) {
        if (permanentId == null) return false;
        return gameData.shields(CreatureDamageRedirectShield.class).stream()
                .anyMatch(shield -> matchesCreatureRedirectShield(gameData, shield, permanentId, sourceId,
                        combatDamage, anySourceNextEvent));
    }

    /** Whether one creature redirect shield covers the damage; see {@link #hasCreatureRedirectShield(GameData, UUID, UUID, boolean, boolean)}. */
    private boolean matchesCreatureRedirectShield(GameData gameData, CreatureDamageRedirectShield shield,
                                                  UUID permanentId, UUID sourceId, boolean combatDamage,
                                                  boolean anySourceNextEvent) {
        return shield.protectedPermanentId().equals(permanentId)
                && !permanentId.equals(shield.redirectTargetId())
                && isAnySourceNextEvent(shield) == anySourceNextEvent
                && (!shield.combatOnly() || combatDamage)
                && (shield.damageSourceId() == null || shield.damageSourceId().equals(sourceId))
                && isRedirectDestination(gameData, shield.redirectTargetId())
                && (gameData.playerIds.contains(shield.redirectTargetId())
                ? true
                : (!shield.isUnlimited() || gameQueryService.isCreature(gameData,
                gameQueryService.findPermanentById(gameData, shield.redirectTargetId()))));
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
