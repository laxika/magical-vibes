package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CombatDamageAssignmentMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How far one combat phase has come, the choices made for its damage and what limits an ability to once in it. A combat
 * phase begins with a new one and leaves a new one behind as it ends, so nothing here has to be cleared. What happened
 * in the combat is not here: {@link com.github.laxika.magicalvibes.model.rules.CombatHistory} reads it from the turn
 * history.
 */
@InCopies(InCopies.Treatment.COPIED)
public class CombatRecords {

    /**
     * The combat damage step that waits: for a player's choice, or on the stack while an effect puts combat damage there
     * (Stack of Paperwork). {@code null} when none does. It goes with its combat phase, so damage whose object was
     * exiled from the stack as the turn ended (CR 725.1b) is never dealt.
     */
    public CombatDamageState waitingDamage;

    /** Whether the combat phase has had a declare blockers step, which is skipped when nothing attacks (CR 508.8). */
    public boolean declareBlockersStep;

    /**
     * The "becomes blocked by one or more [quality] creatures" abilities for which a matching creature has blocked the
     * attacker, each as its source's id, the attacker's id and the ability's {@code TriggeredAbility.limitKey()}: another
     * matching blocker that an effect adds doesn't trigger them again (CR 509.3e).
     */
    public final Set<String> matchingBlockersSeen = ConcurrentHashMap.newKeySet();

    /** The attacking player's damage divisions: attacking-battlefield index, then recipient, then damage. */
    public final Map<Integer, Map<UUID, Integer>> playerAssignments = new HashMap<>();
    /** Damage source, prevention source, recipient, and the allocated prevention amount. */
    public final Map<UUID, Map<UUID, Map<UUID, Integer>>> sharedPreventionAllocations = new HashMap<>();
    /** The assignment mode each creature's controller chose for the combat damage step being dealt, by creature id. */
    public final Map<UUID, CombatDamageAssignmentMode> assignmentModeChoices = new HashMap<>();
    /** The attackers, by battlefield index, whose damage division is still to be chosen. */
    public final List<Integer> pendingIndices = new ArrayList<>();
    /**
     * The defending player's damage divisions for creatures blocking several attackers (CR 510.1d):
     * defending-battlefield index, then attacker, then damage.
     */
    public final Map<Integer, Map<UUID, Integer>> blockerAssignments = new HashMap<>();
    /** The blockers, by battlefield index, whose damage division is still to be chosen. */
    public final List<Integer> pendingBlockerIndices = new ArrayList<>();
    /**
     * Whether damage assignments for the first-strike combat damage step are being collected (the regular step uses
     * {@link #regularStepComplete} instead).
     */
    public boolean firstStrikeAssignmentPhase;
    /** Whether damage assignments for the firstest-strike combat damage step are being collected. */
    public boolean firstestStrikeAssignmentPhase;
    public boolean firstestStrikeStepComplete;
    /**
     * Creatures that had firstest strike as the firstest-strike damage step began: they do not deal damage again in the
     * regular step, while a creature that gains it later does.
     */
    public final Set<UUID> creaturesInFirstestStrikeStep = ConcurrentHashMap.newKeySet();
    /**
     * Creatures that had first strike or double strike as the first-strike damage step began: in the regular step only
     * the other creatures and those that currently have double strike assign damage (CR 510.4).
     */
    public final Set<UUID> creaturesInFirstStrikeStep = ConcurrentHashMap.newKeySet();
    public boolean firstStrikeStepComplete;
    public boolean regularStepComplete;
    /**
     * Permanents tapped by mana abilities their controller activated while declaring attackers or blockers. A player
     * makes the mana for what a declaration costs only after choosing the creatures (CR 508.1i, 509.1e), but the mana is
     * made here before the declaration is submitted, so these creatures were still untapped as they were chosen.
     */
    public final Set<UUID> tappedForManaDuringDeclaration = ConcurrentHashMap.newKeySet();
    /** Whether the declaration being judged costs mana: only then did its player get to activate mana abilities. */
    public boolean declarationCostsMana;
    /** While combat damage is being assigned: each attacker's battlefield index with those of the creatures blocking it. */
    public Map<Integer, List<Integer>> blockerMap;
}
