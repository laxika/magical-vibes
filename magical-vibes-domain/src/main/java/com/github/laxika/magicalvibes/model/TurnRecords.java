package com.github.laxika.magicalvibes.model;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the engine keeps for one turn that is no occurrence of the game: what limits an ability, a permission or a
 * replacement to once each turn, what was true as the turn began, and how far the turn has come. Each turn begins with a
 * new one ({@link GameData#beginTurnRecords}), so nothing here has to be cleared. What happened in the turn is not
 * here: the turn history ({@link GameData#turnHistory()}) records it.
 *
 * <p>A limit belongs to an object, so its record names the permanent, not the card: a permanent that left and came back
 * is a new object, whose limits are unused (CR 400.7).
 */
@InCopies(InCopies.Treatment.COPIED)
public class TurnRecords {

    /** By player, the creatures that were able to attack as each player reached their declare-attackers step this turn. */
    public final Map<UUID, Set<UUID>> creaturesAbleToAttackAtDeclareAttackers = new ConcurrentHashMap<>();

    /** Players who met Knight of Lost Causes' "way behind" condition at any point this turn. */
    public final Set<UUID> playersWhoWereWayBehind = ConcurrentHashMap.newKeySet();

    /**
     * The land drops each player gave up this turn without playing a land, by paying {D} ({@code LandDropCost}): a
     * land play the player may no longer make, which no rules event records. Lands played are read from the turn
     * history ({@link #landsPlayedThisTurn}).
     */
    public final Map<UUID, Integer> landDropsPaid = new ConcurrentHashMap<>();

    /** Tracks which permanent types each player has cast from graveyard this turn via Muldrotha-style effects. */
    public final Map<UUID, Set<CardType>> permanentTypesCastFromGraveyard = new ConcurrentHashMap<>();

    /** Permanents whose once-per-your-turn permission to play or cast a card from a graveyard was used. */
    public final Set<UUID> graveyardCastPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Permanents whose once-per-your-turn land-from-graveyard permission was used. */
    public final Set<UUID> graveyardLandPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Permanents whose once-per-your-turn spell-from-graveyard permission was used. */
    public final Set<UUID> graveyardSpellPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Permanents whose once-per-turn permission to cast a card from exile was used. */
    public final Set<UUID> exileCastPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Permanents whose once-each-turn permission to cast from a library was used. */
    public final Set<UUID> libraryCastPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Permanents whose once-each-turn permission to play the top card of a library, land or spell, was used. */
    public final Set<UUID> libraryPlayPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Permanents that provided their once-each-turn "you may pay {0}" alternative cost (As Foretold). */
    public final Set<UUID> freeCastPermissionsUsed = ConcurrentHashMap.newKeySet();

    /** Per permanent, per ability key, the activations that count towards a limit ("Activate only once each turn"). */
    public final Map<UUID, Map<Integer, Integer>> activatedAbilityUses = new ConcurrentHashMap<>();

    /**
     * As {@link #activatedAbilityUses}, for the abilities a card has in a zone other than the battlefield (CR 602.5b).
     * Keyed by the card's {@link ActivationUseKey}, so a card that moved to another zone and back is a new object
     * (CR 400.7).
     */
    public final Map<ActivationUseKey, Map<Integer, Integer>> zoneObjectAbilityUses = new ConcurrentHashMap<>();

    /**
     * The replacement effects that had already applied to the event each card's latest draw was part of, by card id. A
     * replaced draw never happens (CR 614.6), so a card drawn by its modified event is not "that card" of the
     * instruction (Pact Weapon's ruling), though it was drawn (CR 121.6c): a card is "that card" only of an instruction
     * whose own event the same effects had applied to, none for a spell's or ability's, {@code
     * StackEntry.drawReplacementsApplied} for a draw replacement's payload. Written by {@code DrawService}.
     */
    public final Map<UUID, Set<String>> replacementsAppliedToDraw = new ConcurrentHashMap<>();

    /**
     * How many untapped lands the active player controlled as the turn began, before the untap action, so that lands
     * tapped in response don't change it. Read by {@code UntappedLandsAtTurnStart} (Power Surge).
     */
    public final Map<UUID, Integer> untappedLandsAtTurnStart = new ConcurrentHashMap<>();

    /** How many cards the active player had in hand as the turn began. */
    public final Map<UUID, Integer> handSizeAtTurnStart = new ConcurrentHashMap<>();

    /** Last departure snapshots by card identity, kept for the collection of sacrifice events. */
    public final Map<UUID, Permanent> departedPermanentSnapshots = new ConcurrentHashMap<>();

    /** Controller each departed permanent had immediately before it left the battlefield, keyed by card identity. */
    public final Map<UUID, UUID> departedPermanentControllerIds = new ConcurrentHashMap<>();

    /** Owner of each permanent that left the battlefield this turn, a token's included (CR 111.2), by permanent id. */
    public final Map<UUID, UUID> departedPermanentOwnerIds = new ConcurrentHashMap<>();

    /** Permanents whose replacement of the first draw outside a draw step was used. */
    public final Set<UUID> firstNonDrawStepDrawReplacementsUsed = ConcurrentHashMap.newKeySet();

    /** Players whose speed ability, which triggers only once each turn (CR 702.179d), has triggered this turn. */
    public final Set<UUID> playersWhoseSpeedAbilityTriggered = ConcurrentHashMap.newKeySet();

    /**
     * The once-each-turn limits used this turn, by source permanent or graveyard card and then by the limited
     * ability's key ({@code TriggeredAbility.limitKey()}): "triggers only once each turn" as the ability triggers, "do
     * this only once each turn" (CR 603.2h) as its action is taken, and the first-time marks derived from an ability's
     * key. A graveyard card's entries go when it leaves the graveyard.
     */
    public final Map<UUID, Set<String>> keyedTriggersFired = new ConcurrentHashMap<>();

    /** By source permanent, the creatures for which its "the first time counters are put on it" ability triggered. */
    public final Map<UUID, Set<UUID>> oncePerCreatureTriggersFired = new ConcurrentHashMap<>();

    /** Permanents whose "if you haven't added mana with this ability this turn" ability added mana. */
    public final Set<UUID> permanentsThatAddedManaWithAbility = ConcurrentHashMap.newKeySet();

    /** Permanents that replaced a token creation with a once-each-turn replacement. */
    public final Set<UUID> tokenCreationReplacementsUsed = ConcurrentHashMap.newKeySet();

    /** Players for whom Melira's poison replacement effect has already applied this turn. */
    public final Set<UUID> playersAffectedByMeliraPoisonReplacement = ConcurrentHashMap.newKeySet();

    /** The steps added to the current phase, and the rest of the turn's phases once an effect changed them. */
    public final UpcomingPhases upcomingPhases = new UpcomingPhases();

    /** Original active player while an additional combat is being conducted for another controller. */
    public UUID additionalCombatReturnActivePlayerId;

    /** Whether the engine is processing an inserted beginning phase's untap step. */
    public boolean additionalBeginningPhaseUntapInProgress;

    /**
     * The furthest step each player's own combat phases have reached this turn, a skipped one counting as passed; no
     * entry before a player's first combat phase. Read by {@link GameData#isBeforeFirstCombats}.
     */
    public final Map<UUID, TurnStep> furthestCombatSteps = new ConcurrentHashMap<>();

    /** Whether the active player still has to discard down to their maximum hand size (CR 514.1). */
    public boolean cleanupDiscardPending;

    /**
     * Whether players get priority in the current cleanup step, because a state-based action was performed or an
     * ability triggered in it; another cleanup step then begins after it (CR 514.3a).
     */
    public boolean cleanupStepGivesPriority;

    /** The permanents whose tax on searching libraries (Leonin Arbiter) each player paid. */
    public final Map<UUID, Set<UUID>> paidSearchTaxPermanentIds = new ConcurrentHashMap<>();

    /** The greatest mana value noted by each permanent that observes cards entering exile. */
    public final Map<UUID, Integer> greatestManaValuesNoted = new ConcurrentHashMap<>();

    /** Greatest number of distinct spell or ability sources simultaneously on the stack this turn. */
    public int greatestStackSourceCount;

    /** Whether an extra-turn or similar effect skips the untap step. */
    public boolean untapStepSkipped;

    /**
     * Whether the untap step has yet to begin: a restarted turn's waits until the effect that restarts it has resolved,
     * a restarted game's first one until the choices made as its cards enter are answered.
     */
    public boolean untapStepPending;

    /**
     * Players who took the first draw of the current draw step of theirs, for replacements that exempt "the first card
     * they draw in each of their draw steps" (Notion Thief). Each draw step empties it.
     */
    public final Set<UUID> drawStepFirstDrawTaken = ConcurrentHashMap.newKeySet();

    /** Tapped Time Vaults whose controller declined to skip the turn about to begin: they aren't asked about them again. */
    public final Set<UUID> timeVaultsDeclined = ConcurrentHashMap.newKeySet();

    /** Spells whose mana was paid using a pending any-type mana permission. */
    public final Set<UUID> spellsPaidUsingPendingAnyManaType = ConcurrentHashMap.newKeySet();

    /** By permanent, the labels of the modes chosen for its "choose one that hasn't been chosen this turn" abilities. */
    public final Map<UUID, Set<String>> chosenModeLabels = new ConcurrentHashMap<>();

    /** The modes {@link #chosenModeLabels} of {@code permanentId}. */
    public Set<String> modesChosenFor(UUID permanentId) {
        return chosenModeLabels.getOrDefault(permanentId, Set.of());
    }

    /** Notes that the mode labelled {@code label} was chosen for an ability of {@code permanentId}. */
    public void modeChosen(UUID permanentId, String label) {
        chosenModeLabels.computeIfAbsent(permanentId, id -> ConcurrentHashMap.newKeySet()).add(label);
    }
}
