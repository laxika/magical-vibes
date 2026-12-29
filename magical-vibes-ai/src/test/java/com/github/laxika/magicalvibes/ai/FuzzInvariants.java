package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameLogSegment;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleWhenExactlyTwoSameNameEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Poll-loop game-state invariants for the AI fuzz tests. Checks run from outside the engine
 * between actions, so most use a two-strike rule: a poll can land between two engine steps of
 * a multi-part zone move, and a single observation may be a transient rather than a bug.
 *
 * <p>Each instance tracks the two-strike state for one game — create a fresh instance per
 * game and call {@link #check(GameData)} on every poll.</p>
 */
final class FuzzInvariants {

    /** The engine's log text after the name of a card it removes from the game. */
    private static final String REMOVED_FROM_GAME_SUFFIX = " is removed from the game.";

    /** The engine's log text after the name of a token that ceases to exist outside the battlefield (CR 704.5d). */
    private static final String CEASES_TO_EXIST_SUFFIX = " ceases to exist.";

    private final GameQueryService gameQueryService;
    private final Map<UUID, String> initialCardNames;

    /** Violation observed on the previous poll, keyed by check name. */
    private final Map<String, String> previousViolations = new HashMap<>();

    /**
     * @param initialCardNames identity of every card the game started with, for the
     *                         conservation check: none of these may ever vanish or appear
     *                         in two zones at once
     */
    FuzzInvariants(GameQueryService gameQueryService, Map<UUID, String> initialCardNames) {
        this.gameQueryService = gameQueryService;
        this.initialCardNames = initialCardNames;
    }

    /**
     * Returns a violation description, or {@code null} if all invariants hold. Structural
     * violations (duplicate/corrupt permanents) fail immediately; everything else uses the
     * two-strike rule.
     *
     * <p>A subgame (Shahrazad) plays with the cards of the games suspended beneath it, so card
     * conservation and the zone checks cover every game of the session. The checks for work the
     * engine left undone look only at the game being played: a suspended game legitimately holds
     * a parked spell and runs no state-based actions. The session lock keeps a subgame from
     * starting or ending, and its cards from moving between games, during the check.</p>
     *
     * @param root the game the session started with
     */
    String check(GameData root) {
        root.session.lock.lock();
        try {
            return checkFrames(root.session.frames(), root.session.active());
        } finally {
            root.session.lock.unlock();
        }
    }

    /** The game being played in the session {@code root} started: {@code root} itself, or its innermost subgame. */
    static GameData activeGame(GameData root) {
        root.session.lock.lock();
        try {
            return root.session.active();
        } finally {
            root.session.lock.unlock();
        }
    }

    private String checkFrames(List<GameData> frames, GameData gd) {
        synchronized (gd) {
            for (GameData frame : frames) {
                String structural = findStructuralViolation(frame);
                if (structural != null) {
                    return structural;
                }
            }

            // Skip all other checks while the engine is holding cards aside for a pending
            // choice (e.g. "look at the top N") — they are legitimately outside every zone
            // at that moment, and a duplicate legend or zero-life state may be exactly what
            // the pending choice is about to resolve.
            if (gd.interaction.isAwaitingInput()) {
                return null;
            }

            String violation = confirm("conservation", findConservationViolation(frames));
            if (violation != null) {
                return violation;
            }
            violation = confirm("dangling-entry", findDanglingResolutionEntry(gd));
            if (violation != null) {
                return violation;
            }
            violation = confirm("token-zones", findTokenZoneViolation(frames));
            if (violation != null) {
                return violation;
            }

            // The remaining checks assert states that state-based actions must have cleaned
            // up, and SBAs only run when a player would receive priority — wait for a quiet
            // stack before claiming they failed.
            if (gd.stack.isEmpty()) {
                violation = confirm("sba-toughness", findSbaViolation(gd));
                if (violation != null) {
                    return violation;
                }
                violation = confirm("legend-rule", findLegendRuleViolation(gd));
                if (violation != null) {
                    return violation;
                }
                violation = confirm("attachment", findAttachmentViolation(gd));
                if (violation != null) {
                    return violation;
                }
                violation = confirm("game-over", findGameOverViolation(gd));
                if (violation != null) {
                    return violation;
                }
            }
        }
        return null;
    }

    /** Two-strike rule: report only when the identical violation was seen on the previous poll. */
    private String confirm(String checkKey, String violation) {
        String previous = previousViolations.put(checkKey, violation);
        return violation != null && violation.equals(previous) ? violation : null;
    }

    // ------------------------------------------------------------------
    // Immediate structural checks
    // ------------------------------------------------------------------

    /**
     * Both zones that hold {@link Permanent} objects — battlefields and phased-out permanents —
     * must contain live, unique objects: every permanent has a card, and no permanent appears in
     * two of those lists at once. A permanent in two places was copied rather than moved, and the
     * duplicate goes on to untap, take damage and die on its own. Reported immediately rather than
     * under the two-strike rule because the engine never publishes such a state transiently: both
     * {@code PhasingService} directions remove from the old list before adding to the new one.
     */
    private String findStructuralViolation(GameData gd) {
        Map<UUID, String> permanentZones = new HashMap<>();
        for (UUID pid : gd.orderedPlayerIds) {
            String violation = findZoneStructuralViolation(
                    gd.playerBattlefields.getOrDefault(pid, List.of()),
                    "battlefield of player " + pid, permanentZones);
            if (violation == null) {
                violation = findZoneStructuralViolation(
                        gd.phasedOutPermanents.getOrDefault(pid, List.of()),
                        "phased out under player " + pid, permanentZones);
            }
            if (violation != null) {
                return violation;
            }
        }
        return null;
    }

    /**
     * @param permanentZones permanent id to the zone it was first seen in, carried across every
     *                       zone of every player so a duplicate is caught wherever it shows up
     */
    private String findZoneStructuralViolation(List<Permanent> permanents, String zone,
                                               Map<UUID, String> permanentZones) {
        for (Permanent p : permanents) {
            if (p.getCard() == null) {
                return "invariant violated: permanent " + p.getId() + " in the " + zone
                        + " has a null card";
            }
            String firstZone = permanentZones.putIfAbsent(p.getId(), zone);
            if (firstZone != null) {
                return "invariant violated: permanent " + p.getCard().getName() + " (" + p.getId()
                        + ") is in two zones at once: the " + firstZone + " and the " + zone;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Two-strike checks
    // ------------------------------------------------------------------

    /**
     * Every card the game started with must appear exactly once across all zones:
     * libraries, hands, graveyards, battlefields, phased-out permanents, command zones,
     * exile (which also holds the ante zone) and spells on the stack. The command zone
     * matters for cards that put themselves there as they resolve (Essence of Ajani).
     * Token and copy cards created mid-game are ignored (they may legitimately
     * cease to exist). Permanents are counted via {@link Permanent#cardsLeavingBattlefield()}
     * because those are the objects the engine moves between zones (transformed
     * permanents carry a different face on {@code getCard()}, and melded or merged ones and a
     * Werewhat with an exiled card as its back face are made of several cards). Spells are counted via
     * {@link StackEntry#getPhysicalCard()} for the same reason: a spell cast as an Adventure has the
     * Adventure on {@code getCard()}, a face with an id of its own. A card's back face is counted
     * too, because two physical cards can become one modal double-faced card for the rest of
     * the game (Blurry Visionary): the card put behind lives on only as the fused card's back
     * face. Ordinary double-faced cards get a fresh id for their back face, so counting it
     * never touches the initial pool. A card the game log records as removed from the game
     * (Blacker Lotus tears itself into pieces) or as having ceased to exist (a creature card
     * that Intangible Vibes made a token left the battlefield) has left every zone for good,
     * so it must be found nowhere instead. The zones of every game of the session count
     * together, because a subgame takes its libraries from the game that created it.
     */
    private String findConservationViolation(List<GameData> frames) {
        Map<UUID, Integer> counts = new HashMap<>();
        Set<UUID> goneForGood = new HashSet<>();
        for (GameData frame : frames) {
            countZones(frame, counts);
            goneForGood.addAll(cardsGoneForGood(frame));
        }

        List<String> problems = new ArrayList<>();
        for (Map.Entry<UUID, String> expected : initialCardNames.entrySet()) {
            int count = counts.getOrDefault(expected.getKey(), 0);
            int expectedCount = goneForGood.contains(expected.getKey()) ? 0 : 1;
            if (count != expectedCount) {
                problems.add(expected.getValue() + " (" + expected.getKey() + ") found "
                        + count + " times across all zones");
            }
        }
        return problems.isEmpty() ? null
                : "card conservation violated: " + String.join("; ", problems);
    }

    /** Counts every card in the zones of one game. */
    private void countZones(GameData gd, Map<UUID, Integer> counts) {
        for (UUID pid : gd.orderedPlayerIds) {
            countCardIds(gd.playerDecks.get(pid), counts);
            countCardIds(gd.playerHands.get(pid), counts);
            countCardIds(gd.playerGraveyards.get(pid), counts);
            countCardIds(gd.playerCommandZones.get(pid), counts);
            for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                countPermanentCard(p, counts);
            }
            for (Permanent p : gd.phasedOutPermanents.getOrDefault(pid, List.of())) {
                countPermanentCard(p, counts);
            }
        }
        for (ExiledCardEntry entry : gd.exiledCards) {
            countCard(entry.card(), counts);
        }
        for (StackEntry entry : gd.stack) {
            // Ability entries reference a source card that is already counted in its
            // own zone; copy entries were never part of the initial pool.
            if (entry.isCopy()
                    || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                    || entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
                continue;
            }
            Card physicalCard = entry.getPhysicalCard();
            if (physicalCard != null) {
                countCard(physicalCard, counts);
            }
        }
    }

    /**
     * Ids of the cards the game log reports as removed from the game or as having ceased to
     * exist. The engine keeps such a card in no zone at all, and the log entry naming it is the
     * only trace it leaves.
     */
    private static Set<UUID> cardsGoneForGood(GameData gd) {
        Set<UUID> removed = new HashSet<>();
        synchronized (gd.gameLog) {
            for (GameLogEntry entry : gd.gameLog) {
                List<GameLogSegment> segments = entry.segments();
                if (segments.size() == 2
                        && segments.get(0) instanceof GameLogSegment.CardSegment card
                        && segments.get(1) instanceof GameLogSegment.Text text
                        && (REMOVED_FROM_GAME_SUFFIX.equals(text.value())
                        || CEASES_TO_EXIST_SUFFIX.equals(text.value()))) {
                    removed.add(card.card().getId());
                }
            }
        }
        return removed;
    }

    private void countPermanentCard(Permanent permanent, Map<UUID, Integer> counts) {
        if (permanent.getOriginalCard() != null) {
            countCardIds(permanent.cardsLeavingBattlefield(), counts);
        }
    }

    private void countCardIds(List<Card> cards, Map<UUID, Integer> counts) {
        if (cards == null) {
            return;
        }
        for (Card c : cards) {
            countCard(c, counts);
        }
    }

    /** Counts a card and, when it is a different object id, the card fused behind it as its back face. */
    private void countCard(Card card, Map<UUID, Integer> counts) {
        counts.merge(card.getId(), 1, Integer::sum);
        Card backFace = card.getBackFaceCard();
        if (backFace != null && !backFace.getId().equals(card.getId())) {
            counts.merge(backFace.getId(), 1, Integer::sum);
        }
    }

    /**
     * With no interaction active or queued, no stack entry may be parked in
     * {@link GameData#pendingEffectResolutionEntry}: completion handlers must either resume
     * the entry's resolution or clear it. A dangling entry silently truncates the spell's
     * remaining effects and can duplicate its card when a later flow resumes it against a
     * changed board (the Beacon of Unrest graveyard-choice bug).
     */
    private String findDanglingResolutionEntry(GameData gd) {
        if (gd.pendingEffectResolutionEntry == null || !gd.pendingInteractions.isEmpty()) {
            return null;
        }
        Card card = gd.pendingEffectResolutionEntry.getCard();
        return "dangling pendingEffectResolutionEntry: '"
                + (card != null ? card.getName() : "<no card>")
                + "' is parked mid-resolution but no interaction is active or queued";
    }

    /**
     * A token must not remain in any zone other than the battlefield after state-based actions (CR 111.7).
     * Token cards, such as the Time Walks that Time Sidewalk creates, persist in every zone and are exempt.
     */
    private String findTokenZoneViolation(List<GameData> frames) {
        List<String> problems = new ArrayList<>();
        for (GameData frame : frames) {
            appendTokenProblems(frame, problems);
        }
        return problems.isEmpty() ? null
                : "token outside the battlefield: " + String.join("; ", problems);
    }

    private void appendTokenProblems(GameData gd, List<String> problems) {
        for (UUID pid : gd.orderedPlayerIds) {
            appendTokenProblems(gd.playerHands.get(pid), "hand", problems);
            appendTokenProblems(gd.playerDecks.get(pid), "library", problems);
            appendTokenProblems(gd.playerGraveyards.get(pid), "graveyard", problems);
            appendTokenProblems(gd.playerCommandZones.get(pid), "command zone", problems);
        }
        for (ExiledCardEntry entry : gd.exiledCards) {
            if (mustCeaseOutsideBattlefield(entry.card())) {
                problems.add("token card " + entry.card().getName() + " (" + entry.card().getId()
                        + ") is in exile");
            }
        }
    }

    private static boolean mustCeaseOutsideBattlefield(Card card) {
        return card.isToken() && !card.isTokenCard();
    }

    private void appendTokenProblems(List<Card> cards, String zoneName, List<String> problems) {
        if (cards == null) {
            return;
        }
        for (Card c : cards) {
            if (mustCeaseOutsideBattlefield(c)) {
                problems.add("token card " + c.getName() + " (" + c.getId() + ") is in a " + zoneName);
            }
        }
    }

    /**
     * With an empty stack and no pending input, state-based actions must have
     * finished: no creature with toughness &le; 0 may still be on a battlefield.
     * (Toughness only — lethal-damage SBAs are excluded because indestructible
     * and regeneration make them unreliable to verify from outside the engine.)
     */
    private String findSbaViolation(GameData gd) {
        List<String> problems = new ArrayList<>();
        for (UUID pid : gd.orderedPlayerIds) {
            for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                if (gameQueryService.isCreature(gd, p)) {
                    int toughness = gameQueryService.getEffectiveToughness(gd, p);
                    if (toughness <= 0) {
                        problems.add(p.getCard().getName() + " (" + p.getId() + ") has toughness "
                                + toughness + " but survived state-based actions");
                    }
                }
            }
        }
        return problems.isEmpty() ? null : "SBA violation: " + String.join("; ", problems);
    }

    /**
     * CR 704.5j — with an empty stack and no pending input, no player may control two or
     * more legendary permanents with the same name that the legend rule applies to. Mirrors
     * {@code LegendRuleService}: effective names and supertypes (e.g. In Bolas's Clutches),
     * every active {@link IgnoreLegendRuleEffect} judged by the permanents its subject names
     * (Mirror Gallery's every permanent, Council of Reeds' creatures you control), and
     * {@link IgnoreLegendRuleWhenExactlyTwoSameNameEffect} when its set names exactly two.
     */
    private String findLegendRuleViolation(GameData gd) {
        return gameQueryService.withQueryScope(gd, () -> findLegendRuleViolationInScope(gd));
    }

    private String findLegendRuleViolationInScope(GameData gd) {
        List<String> problems = new ArrayList<>();
        Set<UUID> exemptIds = null;
        for (UUID pid : gd.orderedPlayerIds) {
            Map<String, List<Permanent>> legendaryByName = new LinkedHashMap<>();
            for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                if (gameQueryService.hasEffectiveSupertype(gd, p, CardSupertype.LEGENDARY)) {
                    String name = gameQueryService.getEffectiveName(gd, p);
                    if (name != null && !name.isEmpty()) {
                        legendaryByName.computeIfAbsent(name, k -> new ArrayList<>()).add(p);
                    }
                }
            }
            for (Map.Entry<String, List<Permanent>> e : legendaryByName.entrySet()) {
                if (e.getValue().size() < 2) {
                    continue;
                }
                if (exemptIds == null) {
                    exemptIds = legendRuleExemptPermanentIds(gd);
                }
                Set<UUID> exempt = exemptIds;
                long nonExempt = e.getValue().stream().filter(p -> !exempt.contains(p.getId())).count();
                if (nonExempt >= 2) {
                    problems.add("player " + pid + " controls " + nonExempt
                            + " legendary permanents named " + e.getKey());
                }
            }
        }
        return problems.isEmpty() ? null : "legend rule violated: " + String.join("; ", problems);
    }

    /** Every battlefield permanent an active legend-rule exemption leaves alone. */
    private Set<UUID> legendRuleExemptPermanentIds(GameData gd) {
        Set<UUID> exempt = new HashSet<>();
        for (GameQueryService.ActiveStaticEffect<IgnoreLegendRuleEffect> active
                : gameQueryService.activeStaticEffects(gd, IgnoreLegendRuleEffect.class)) {
            for (UUID pid : gd.orderedPlayerIds) {
                for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                    if (gameQueryService.staticSubjectNames(gd, active.source(), active.controllerId(), pid, p,
                            active.effect().permanents())) {
                        exempt.add(p.getId());
                    }
                }
            }
        }
        for (GameQueryService.ActiveStaticEffect<IgnoreLegendRuleWhenExactlyTwoSameNameEffect> active
                : gameQueryService.activeStaticEffects(gd, IgnoreLegendRuleWhenExactlyTwoSameNameEffect.class)) {
            String name = gameQueryService.getEffectiveName(gd, active.source());
            if (name == null) {
                continue;
            }
            List<UUID> named = new ArrayList<>();
            for (UUID pid : gd.orderedPlayerIds) {
                for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                    if (name.equals(gameQueryService.getEffectiveName(gd, p))
                            && gameQueryService.staticSubjectNames(gd, active.source(), active.controllerId(), pid,
                            p, active.effect().counted())) {
                        named.add(p.getId());
                    }
                }
            }
            if (named.size() == 2) {
                exempt.addAll(named);
            }
        }
        return exempt;
    }

    /**
     * CR 704.5m/n — with an empty stack and no pending input, every aura must be attached
     * to an existing object or player, and attached equipment's host must exist. An aura's
     * object may also be a card in a graveyard or hand, because Auras such as Spellweaver
     * Volute ("Enchant instant card in a graveyard") enchant cards outside the battlefield
     * (CR 702.5a). An Aura with "Enchant zone" (Zone of Flame) enchants a zone, which is neither an
     * object nor a player, so it has no host to point at and the engine's sweep leaves it alone too.
     * Attachment <em>legality</em> (enchant restrictions, protection) is
     * deliberately not re-checked here — that would duplicate {@code AuraAttachmentService}
     * and drift; this only catches attachments the SBA sweep lost track of entirely.
     * Aura and Equipment status is read from effective characteristics, because a face-down
     * permanent (a manifested or cloaked Aura card) has no subtypes (CR 708.2a, CR 701.58a) and so is not an
     * Aura that needs a host.
     */
    private String findAttachmentViolation(GameData gd) {
        return gameQueryService.withQueryScope(gd, () -> findAttachmentViolationInScope(gd));
    }

    private String findAttachmentViolationInScope(GameData gd) {
        Set<UUID> permanentIds = new HashSet<>();
        Set<UUID> auraHostIds = new HashSet<>();
        for (UUID pid : gd.orderedPlayerIds) {
            for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                permanentIds.add(p.getId());
            }
            for (Card c : gd.playerGraveyards.getOrDefault(pid, List.of())) {
                auraHostIds.add(c.getId());
            }
            for (Card c : gd.playerHands.getOrDefault(pid, List.of())) {
                auraHostIds.add(c.getId());
            }
        }
        auraHostIds.addAll(permanentIds);
        auraHostIds.addAll(gd.playerIds);

        List<String> problems = new ArrayList<>();
        for (UUID pid : gd.orderedPlayerIds) {
            for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                boolean isAura = gameQueryService.hasEffectiveSubtype(gd, p, CardSubtype.AURA);
                boolean isEquipment = gameQueryService.hasEffectiveSubtype(gd, p, CardSubtype.EQUIPMENT);
                UUID attachedTo = p.getAttachedTo();
                if (isAura) {
                    if (attachedTo == null) {
                        if (p.getCard().isEnchantZone()) {
                            continue;
                        }
                        problems.add("aura " + p.getCard().getName() + " (" + p.getId()
                                + ") is on the battlefield attached to nothing");
                    } else if (!auraHostIds.contains(attachedTo)) {
                        problems.add("aura " + p.getCard().getName() + " (" + p.getId()
                                + ") is attached to nonexistent object " + attachedTo);
                    }
                } else if (isEquipment && attachedTo != null && !permanentIds.contains(attachedTo)) {
                    problems.add("equipment " + p.getCard().getName() + " (" + p.getId()
                            + ") is attached to nonexistent permanent " + attachedTo);
                }
            }
        }
        return problems.isEmpty() ? null : "attachment violation: " + String.join("; ", problems);
    }

    /**
     * CR 704.5a–c — with an empty stack and no pending input, a player at 0 or less life
     * (or with 10+ poison counters) must have lost: the game's status must be FINISHED.
     * Mirrors the guards in {@code GameOutcomeService.checkWinCondition} (can't-lose
     * effects, loss-type prevention, mid-resolution deferral) so states those legitimately
     * allow are not reported.
     */
    private String findGameOverViolation(GameData gd) {
        if (gd.status != GameStatus.RUNNING || gd.deferPlayerLossCheck) {
            return null;
        }
        for (UUID pid : gd.orderedPlayerIds) {
            int life = gd.getLife(pid);
            int poison = gd.playerPoisonCounters.getOrDefault(pid, 0);
            if (life > 0 && poison < 10) {
                continue;
            }
            if (!gameQueryService.canPlayerLoseGame(gd, pid)) {
                continue;
            }
            boolean loseFromLife = life <= 0 && gameQueryService.canPlayerLoseFromLife(gd, pid);
            boolean loseFromPoison = poison >= 10;
            if (!loseFromLife && !loseFromPoison) {
                continue;
            }
            return "game not finished: player " + pid + " is at " + life + " life / " + poison
                    + " poison with an empty stack, but the loss SBA has not ended the game";
        }
        return null;
    }
}
