package com.github.laxika.magicalvibes.model;


import java.util.*;

/**
 * Mutable state object that tracks all combat damage across both phases (first strike and regular).
 * It lives in the domain model because a card can put the completed damage assignment on the stack,
 * where the state must survive until the stack entry resolves.
 */
public class CombatDamageState {

    /**
     * Redirect shields (floating effects whose payload is a {@link SourcePermanentAndControllerNextDamageRedirectShield})
     * in force at the start of this simultaneous damage event.
     */
    public List<com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect> sharedRedirectShields = List.of();
    /** The next-damage shields ({@link SourceNextDamageToAnyTargetShield}) in force at the start of the event. */
    public List<com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect> sourceDamageShields = List.of();
    /**
     * The one-shot {@link SourceKeyedRedirectShield}s a damage step's combat damage already used: all of a step's combat
     * damage is dealt at once (CR 510.2), so each keeps redirecting the rest of its source's damage in that step.
     * Cleared as each damage step begins.
     */
    public final List<com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect> usedSourceKeyedRedirects =
            new ArrayList<>();

    /** Pending replacement choices must finish before simultaneous damage is applied. */
    public int pendingOptionalDamageChoices;
    public boolean awaitingOptionalDamageChoices;

    /** Whether the proliferatelink check for this simultaneous damage event has been made. */
    public boolean proliferateLinksChecked;
    /** Whether this step is parked on the proliferating its proliferatelink sources earned. */
    public boolean parkedForProliferateLinks;
    /** Times each controller still has to proliferate for proliferatelink damage dealt in this event. */
    public final Map<UUID, Integer> pendingProliferateLinks = new java.util.LinkedHashMap<>();

    public int damageToDefendingPlayer;
    public int poisonDamageToDefendingPlayer;
    public int unpreventableDamageToDefendingPlayer;
    public int damageRedirectedToGuard;
    public int infectDamageRedirectedToGuard;
    public boolean deathtouchDamageRedirectedToGuard;

    public final Set<Integer> deadAttackerIndices = new TreeSet<>(Collections.reverseOrder());
    public final Set<Integer> deadDefenderIndices = new TreeSet<>(Collections.reverseOrder());
    public final Map<Integer, Integer> atkDamageTaken = new HashMap<>();
    public final Map<Integer, Integer> defDamageTaken = new HashMap<>();
    public final Map<Integer, Map<UUID, Integer>> atkDamageTakenBySource = new HashMap<>();
    public final Map<Integer, Map<UUID, Integer>> defDamageTakenBySource = new HashMap<>();
    public final Map<Integer, Integer> unpreventableAtkDamageTaken = new HashMap<>();
    public final Map<Integer, Integer> unpreventableDefDamageTaken = new HashMap<>();

    /**
     * The step's damage as it is dealt, one record for each source and recipient, recorded in the turn's damage
     * history all at once when the step's damage has been dealt (CR 510.2), with each permanent's excess damage.
     */
    public final List<com.github.laxika.magicalvibes.model.rules.DamageRecord> pendingDamageRecords =
            new ArrayList<>();
    /** The excess damage (CR 120.10) each creature and planeswalker was dealt by the step's damage, once it is dealt. */
    public final Map<UUID, Integer> combatExcessDamage = new LinkedHashMap<>();
    /** The -1/-1 counters the step's infect and wither damage put on each permanent, by the player who put them. */
    public final Map<UUID, Map<UUID, Integer>> minusOneCountersPut = new LinkedHashMap<>();
    public final Map<UUID, Integer> markedDamageBeforeStep = new HashMap<>();
    public final Map<UUID, Integer> toughnessBeforeStep = new HashMap<>();
    public final Map<UUID, Integer> lethalDamageThresholdBeforeStep = new HashMap<>();
    public final Map<UUID, Integer> loyaltyBeforeStep = new HashMap<>();

    public final Set<Integer> deathtouchDamagedAttackerIndices = new HashSet<>();
    public final Set<Integer> deathtouchDamagedDefenderIndices = new HashSet<>();
    public final Map<UUID, Integer> damageToPlaneswalkers = new HashMap<>();

    public final Map<Permanent, Integer> combatDamageDealt = new HashMap<>();
    public final Map<Permanent, Integer> combatDamageDealtToPlayer = new HashMap<>();
    /**
     * The player each damaging creature dealt its combat damage to, and with the three maps after it the normal,
     * infect and unpreventable damage totals per player before aggregate prevention. Prevention is applied to each
     * player's totals separately, before lifelink and state-based actions, and "deals combat damage to a player"
     * abilities are grouped by the damaged player and the source's controller, so a myriad copy that damages
     * another opponent uses that opponent. Game snapshots copy these maps.
     */
    public final Map<Permanent, UUID> combatDamagePlayerRecipients = new HashMap<>();
    public final Map<UUID, Integer> normalDamageToPlayers = new LinkedHashMap<>();
    public final Map<UUID, Integer> infectDamageToPlayers = new LinkedHashMap<>();
    public final Map<UUID, Integer> unpreventableDamageToPlayers = new LinkedHashMap<>();
    public final Map<Permanent, Integer> combatDamageDealtToPlaneswalker = new HashMap<>();
    public final Map<Permanent, Map<UUID, Integer>> combatDamageAmountsToBattles = new HashMap<>();
    public final Map<Permanent, Map<UUID, Integer>> combatDamageAmountsToPlaneswalkers = new HashMap<>();
    public final Map<Permanent, Set<UUID>> combatDamageRecipientControllers = new HashMap<>();
    public final Map<Permanent, List<UUID>> combatDamageDealtToCreatures = new HashMap<>();
    public final Set<UUID> combatDamageToBlockingCreatureSources = new HashSet<>();
    public final Map<Permanent, UUID> combatDamageDealerControllers = new HashMap<>();

    /**
     * The abilities the step's damage triggered that wait on the stack while the state-based actions run, put back
     * above the abilities those actions trigger: "whenever a creature is dealt damage" and its kin, the "whenever a
     * source deals damage" reflections with "whenever damage is dealt to a player", and the "whenever this creature
     * deals damage to a creature" abilities of the dealers and of the watchers. Filled and read within one step.
     */
    public final List<StackEntry> heldGlobalDamageTriggers = new ArrayList<>();
    public final List<StackEntry> heldSourceDamageReflectionTriggers = new ArrayList<>();
    public final List<StackEntry> heldSelfAllyDamageReflectionTriggers = new ArrayList<>();
    public final List<StackEntry> heldWatcherAllyDamageReflectionTriggers = new ArrayList<>();
    /**
     * What the trigger pipeline read of the step's abilities as the damage was dealt, for the abilities it triggers
     * after the state-based actions; set and cleared within one step, so it is never copied.
     */
    public Object combatTriggerSnapshot;

    /** Redirected combat damage each source dealt to each player in this damage step, keyed by recipient. */
    public final Map<UUID, Map<Permanent, Integer>> redirectedCombatDamageToPlayers = new LinkedHashMap<>();

    public final Map<Permanent, Map<UUID, Integer>> combatDamageAmountsToCreatures = new HashMap<>();
    public final Map<UUID, UUID> combatDamageTargetControllers = new HashMap<>();
    public final Map<UUID, Permanent> pendingDralnuReplacementTargets = new LinkedHashMap<>();
    public final Map<UUID, Integer> pendingDralnuReplacementDamage = new LinkedHashMap<>();
    public boolean defenderDamageAsInfect;
    /** Whether each player's damage of the step is dealt as infect, judged before the step changes a life total. */
    public final Map<UUID, Boolean> damageAsInfectToPlayers = new HashMap<>();

    /**
     * The combat damage assigned in this step, collected per recipient before replacement and
     * prevention effects apply: each recipient's portions become one damage event (CR 510.2).
     */
    public final Map<UUID, List<com.github.laxika.magicalvibes.model.replacement.DamagePortion>> collectedPortions =
            new LinkedHashMap<>();
    /** Damage events of this step still to be run through their recipients' replacement effects. */
    public final List<com.github.laxika.magicalvibes.model.replacement.DamageEvent> pendingDamageEvents =
            new ArrayList<>();
    /** Creatures a prevention effect shuffles into their owners' libraries once the step's damage is dealt. */
    public final Map<UUID, Permanent> permanentsToShuffleAfterDamage = new LinkedHashMap<>();
}
