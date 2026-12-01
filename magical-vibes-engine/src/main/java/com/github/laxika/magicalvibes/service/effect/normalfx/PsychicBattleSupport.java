package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PsychicBattleRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.MultiSpellTargetLegality;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PsychicBattleSupport {

    /**
     * How many whole target lists the search for a constraint-meeting completion may judge before it gives up and
     * withholds the new target. Only multi-target constraints beyond distinct targets (shared types, one per
     * controller, a total mana value) reach that search, and their spells have few targets.
     */
    private static final int MAX_CONSTRAINT_SEARCH_LISTS = 4096;

    private final TargetLegalityService targetLegalityService;
    private final PlayerInputService playerInputService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;

    public StackEntry findTargetEntry(GameData gameData, UUID cardId) {
        for (int i = gameData.stack.size() - 1; i >= 0; i--) {
            StackEntry entry = gameData.stack.get(i);
            if (entry.isIdentifiedBy(cardId)) {
                return entry;
            }
        }
        // A spell copy still waiting for its new targets is not on the stack yet (CR 707.10c).
        StackEntry staged = CopySupport.findStagedCopy(gameData, cardId);
        if (staged != null) {
            return staged;
        }
        // Legacy card-id reference: an ability sharing the spell's source card (a delayed copy
        // trigger, say) must not shadow the spell itself, so match the card only as a fallback.
        for (int i = gameData.stack.size() - 1; i >= 0; i--) {
            StackEntry entry = gameData.stack.get(i);
            if (entry.getCard() != null && entry.getCard().getId().equals(cardId)) {
                return entry;
            }
        }
        return null;
    }

    public List<UUID> targetIds(StackEntry entry) {
        List<UUID> ids = new ArrayList<>();
        if (entry.getTargetId() != null) {
            ids.add(entry.getTargetId());
        }
        if (!entry.getTargetIds().isEmpty()) {
            ids.addAll(entry.getDeclaredTargetIds());
        } else if (!entry.getTargetCardIds().isEmpty()) {
            List<UUID> cardIds = entry.getTargetCardIds();
            // A graveyard-targeting spell mirrors its first target in both targetId and targetCardIds.
            boolean mirrorsTargetId = entry.getTargetId() != null && entry.getTargetId().equals(cardIds.getFirst());
            ids.addAll(mirrorsTargetId ? cardIds.subList(1, cardIds.size()) : cardIds);
        }
        return ids;
    }

    public List<UUID> collectLegalAlternatives(GameData gameData, StackEntry entry, int targetIndex) {
        List<UUID> chosen = targetIds(entry);
        if (targetIndex < 0 || targetIndex >= chosen.size()) {
            return List.of();
        }

        Set<UUID> candidates = collectCandidates(gameData, entry);
        List<UUID> valid = gameQueryService.withQueryScope(gameData, () -> {
            GroupRetarget groupRetarget = usesTargetGroups(entry)
                    ? new GroupRetarget(groupLegality(gameData, entry, chosen.size()), chosen, candidates)
                    : null;
            List<UUID> legal = new ArrayList<>();
            for (UUID candidate : candidates) {
                if (chosen.get(targetIndex).equals(candidate)) {
                    continue;
                }
                if (groupRetarget != null
                        ? groupRetarget.offers(targetIndex, candidate)
                        : isLegalReplacement(gameData, entry, targetIndex, candidate)) {
                    legal.add(candidate);
                }
            }
            return legal;
        });
        return gameQueryService.choosablePermanentIds(gameData, valid);
    }

    /**
     * Whether the target at {@code targetIndex} can't stay because the changes already made to earlier targets of
     * a target-group spell need it changed to keep the targets distinct (CR 115.3), as in the second half of a
     * swap. Choosing new targets one position at a time passes through such a list; the choice at this position
     * then has to change the target.
     */
    public boolean mustChangeTarget(GameData gameData, StackEntry entry, int targetIndex) {
        if (!usesTargetGroups(entry)) {
            return false;
        }
        List<UUID> current = targetIds(entry);
        if (targetIndex < 0 || targetIndex >= current.size()) {
            return false;
        }
        return gameQueryService.withQueryScope(gameData, () -> !new GroupRetarget(
                groupLegality(gameData, entry, current.size()), current, collectCandidates(gameData, entry))
                .canKeep(targetIndex));
    }

    public boolean queueNextChoice(GameData gameData, Card sourceCard, UUID controllerId,
                                   UUID spellCardId, int targetIndex) {
        StackEntry entry = findTargetEntry(gameData, spellCardId);
        if (entry == null) {
            return false;
        }
        PendingMayAbility prompt = nextChoicePrompt(gameData, sourceCard, controllerId, entry, spellCardId, targetIndex);
        if (prompt == null) {
            return false;
        }
        gameData.pendingMayAbilities.addFirst(prompt);
        return true;
    }

    /**
     * The "Change the target of ...?" prompt for the first target position at or after {@code targetIndex}
     * that has a legal replacement, or {@code null} when no remaining position can be changed.
     */
    public PendingMayAbility nextChoicePrompt(GameData gameData, Card sourceCard, UUID controllerId,
                                              StackEntry entry, int targetIndex) {
        return nextChoicePrompt(gameData, sourceCard, controllerId, entry, entry.getTargetableId(), targetIndex);
    }

    private PendingMayAbility nextChoicePrompt(GameData gameData, Card sourceCard, UUID controllerId,
                                               StackEntry entry, UUID spellCardId, int targetIndex) {
        if (entry.isNonTargeting()) {
            return null;
        }
        List<UUID> targets = targetIds(entry);
        for (int index = Math.max(0, targetIndex); index < targets.size(); index++) {
            if (!collectLegalAlternatives(gameData, entry, index).isEmpty()) {
                return new PendingMayAbility(
                        sourceCard,
                        controllerId,
                        List.of(new PsychicBattleRetargetEffect(spellCardId, index)),
                        "Change the target of " + FaceDownVisibility.nameShownTo(gameData, entry, controllerId) + "?"
                );
            }
        }
        return null;
    }

    public void replaceTarget(StackEntry entry, int targetIndex, UUID targetId) {
        if (!entry.getDamageAssignments().isEmpty()) {
            UUID original = targetIds(entry).get(targetIndex);
            Integer amount = entry.getDamageAssignments().remove(original);
            if (amount != null) entry.getDamageAssignments().put(targetId, amount);
        }
        if (entry.getTargetId() != null) {
            if (targetIndex == 0) {
                if (entry.getTargetIds().isEmpty() && !entry.getTargetCardIds().isEmpty()
                        && entry.getTargetId().equals(entry.getTargetCardIds().getFirst())) {
                    entry.replaceTargetCardIdAt(0, targetId);
                }
                entry.setTargetId(targetId);
                return;
            }
            int flatIndex = targetIndex - 1;
            if (!entry.getTargetIds().isEmpty()) {
                entry.replaceTargetIdAt(flatIndex, targetId);
            } else {
                entry.replaceTargetCardIdAt(flatIndex, targetId);
            }
            return;
        }
        if (!entry.getTargetIds().isEmpty()) {
            entry.replaceTargetIdAt(targetIndex, targetId);
        } else {
            entry.replaceTargetCardIdAt(targetIndex, targetId);
        }
    }

    public void beginPermanentChoice(GameData gameData, Card sourceCard, UUID controllerId,
                                     UUID spellCardId, int targetIndex) {
        StackEntry entry = findTargetEntry(gameData, spellCardId);
        if (entry == null) {
            return;
        }
        List<UUID> validTargets = collectLegalAlternatives(gameData, entry, targetIndex);
        if (validTargets.isEmpty()) {
            return;
        }
        gameData.interaction.setPermanentChoiceContext(
                new com.github.laxika.magicalvibes.model.PermanentChoiceContext.PsychicBattleRetarget(
                        spellCardId, controllerId, sourceCard, targetIndex));
        playerInputService.beginAnyTargetChoice(gameData, controllerId,
                validTargets.stream().filter(id -> !gameData.playerIds.contains(id)).toList(),
                validTargets.stream().filter(gameData.playerIds::contains).toList(),
                "Choose a new target for " + FaceDownVisibility.nameShownTo(gameData, entry, controllerId) + ".");
    }

    /**
     * Starts the next step of a "choose new targets" sequence (CR 115.7d) at the first target position
     * at or after {@code fromIndex} that has a legal replacement. The chooser may keep the current target
     * (it is offered alongside the legal replacements) or pick a replacement; the choice is then handled by
     * the {@code SpellRetarget} context, which continues with the following target.
     *
     * @return whether a choice was started; false when no remaining position can be changed
     */
    public boolean beginEachTargetChoice(GameData gameData, StackEntry entry, UUID chooserId, int fromIndex) {
        List<UUID> current = targetIds(entry);
        for (int index = Math.max(0, fromIndex); index < current.size(); index++) {
            List<UUID> alternatives = collectLegalAlternatives(gameData, entry, index);
            if (alternatives.isEmpty()) {
                continue;
            }
            boolean mustChange = mustChangeTarget(gameData, entry, index);
            List<UUID> choices = new ArrayList<>();
            if (!mustChange) {
                choices.add(current.get(index));
            }
            choices.addAll(alternatives);
            gameData.interaction.setPermanentChoiceContext(
                    new com.github.laxika.magicalvibes.model.PermanentChoiceContext.SpellRetarget(
                            entry.getTargetableId(), index, null, chooserId, true));
            playerInputService.beginAnyTargetChoice(gameData, chooserId,
                    choices.stream().filter(id -> !gameData.playerIds.contains(id)).toList(),
                    choices.stream().filter(gameData.playerIds::contains).toList(),
                    "Choose the new target for target " + (index + 1) + " of "
                            + FaceDownVisibility.nameShownTo(gameData, entry, chooserId)
                            + (mustChange
                            ? " (the current target can't stay alongside the new ones)."
                            : " (choose the current target to leave it unchanged)."));
            return true;
        }
        return false;
    }

    private Set<UUID> collectCandidates(GameData gameData, StackEntry entry) {
        Set<UUID> candidates = new LinkedHashSet<>();
        if (entry.getTargetZone() == Zone.STACK) {
            for (StackEntry stackEntry : gameData.stack) {
                if (!entry.isIdentifiedBy(stackEntry.getTargetableId())) {
                    candidates.add(stackEntry.getTargetableId());
                }
            }
            StackEntry resolving = gameData.pendingEffectResolutionEntry;
            if (resolving != null && !entry.isIdentifiedBy(resolving.getTargetableId())) {
                candidates.add(resolving.getTargetableId());
            }
        } else if (entry.getTargetZone() == Zone.GRAVEYARD) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                gameData.playerGraveyards.getOrDefault(playerId, List.of())
                        .forEach(card -> candidates.add(card.getId()));
            }
        } else {
            gameData.forEachPermanent((playerId, permanent) -> candidates.add(permanent.getId()));
            candidates.addAll(gameData.orderedPlayerIds);
        }
        return candidates;
    }

    /**
     * Whether new targets for {@code entry} are judged per target group position by {@link GroupRetarget}: a
     * spell whose targets are a target-group list, rather than an ability, a divided-damage spell or a spell with
     * a separately stored primary target.
     */
    private boolean usesTargetGroups(StackEntry entry) {
        return entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                && dividedDamage(entry) == null
                && !entry.getTargetIds().isEmpty()
                && entry.getTargetId() == null
                && !entry.getCard().getTargetGroups().isEmpty();
    }

    private com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect dividedDamage(StackEntry entry) {
        if (entry.getDamageAssignments().isEmpty()) {
            return null;
        }
        return entry.getEffectsToResolve().stream()
                .filter(com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect.class::cast)
                .findFirst().orElse(null);
    }

    private MultiSpellTargetLegality groupLegality(GameData gameData, StackEntry entry, int targetCount) {
        boolean onStack = entry.getTargetZone() == Zone.STACK;
        return targetLegalityService.multiSpellTargetLegality(gameData, entry.getCard(), targetCount,
                entry.getControllerId(), onStack ? 0 : entry.getXValue(), entry.isKicked(), onStack);
    }

    private boolean isLegalReplacement(GameData gameData, StackEntry entry, int targetIndex, UUID candidate) {
        var divided = dividedDamage(entry);
        if (divided != null) {
            var targetedDamage = new com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect(
                    divided.totalDamage(), divided.orderedAmounts(), divided.mode(), divided.targetRestriction(),
                    divided.maxTargets(), divided.canTargetPlayers(), divided.damagedCreaturesCantBlock(), false,
                    divided.tapDamagedCreatures(), divided.damagedPlayersCantCastNoncreatureSpells(),
                    divided.canTargetPlaneswalkers());
            List<CardEffect> effects = List.of(targetedDamage);
            var ability = new com.github.laxika.magicalvibes.model.ActivatedAbility(false, null,
                    effects, "retarget", entry.getTargetFilter());
            try {
                targetLegalityService.validateActivatedAbilityTargeting(gameData, entry.getControllerId(),
                        ability, effects, candidate, entry.getTargetZone(), entry.getCard(), entry.getXValue());
                return true;
            } catch (IllegalStateException ignored) {
                return false;
            }
        }
        if (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            var ability = new com.github.laxika.magicalvibes.model.ActivatedAbility(false, null,
                    List.copyOf(entry.getEffectsToResolve()), "retarget", entry.getTargetFilter());
            try {
                targetLegalityService.validateActivatedAbilityTargeting(gameData, entry.getControllerId(),
                        ability, entry.getEffectsToResolve(), candidate, entry.getTargetZone(),
                        entry.getCard(), entry.getXValue());
                return true;
            } catch (IllegalStateException ignored) {
                return false;
            }
        }
        if (entry.getTargetZone() == Zone.STACK) {
            return targetLegalityService.checkSpellTargetOnStack(
                    gameData, candidate, entry.getTargetFilter() != null
                            ? entry.getTargetFilter() : entry.getCard().getTargetFilter(),
                    entry.getControllerId()).isEmpty();
        }
        if (entry.getTargetZone() == Zone.GRAVEYARD) {
            return targetLegalityService.checkGraveyardRetargetCandidate(
                    gameData, entry.getCard(), candidate, entry.getControllerId()).isEmpty();
        }
        if (entry.getTargetFilter() != null) {
            var permanent = gameQueryService.findPermanentById(gameData, candidate);
            if (permanent == null && entry.getTargetFilter() instanceof PermanentPredicateTargetFilter) {
                return false;
            }
            if (permanent != null && predicateEvaluationService.checkTargetFilter(
                    entry.getTargetFilter(), permanent, FilterContext.of(gameData)).isPresent()) {
                return false;
            }
        }
        return targetLegalityService.checkSpellTargeting(
                gameData, entry.getCard(), candidate, null, entry.getControllerId()).isEmpty();
    }

    /**
     * Choosing new targets for a target-group spell one position at a time (CR 115.7d, 707.10c). The positions
     * before the one being chosen are settled. Each later position either keeps its target, which stays even if it
     * has become illegal, or changes to a target legal at that position on its own. A new target is offered when
     * such a completion exists that keeps the targets distinct where they must differ (CR 115.3) and meets the
     * spell's constraints between positions.
     *
     * <p>Distinctness alone is a matching of later positions to their options, decided exactly. A list the matching
     * finds that still breaks another constraint is searched further, bounded by
     * {@link #MAX_CONSTRAINT_SEARCH_LISTS}; a search that runs out withholds the new target.</p>
     */
    private static final class GroupRetarget {

        private final MultiSpellTargetLegality legality;
        private final List<UUID> current;
        private final Set<UUID> candidates;
        private final List<List<UUID>> options;

        private GroupRetarget(MultiSpellTargetLegality legality, List<UUID> current, Set<UUID> candidates) {
            this.legality = legality;
            this.current = List.copyOf(current);
            this.candidates = candidates;
            this.options = new ArrayList<>(java.util.Collections.nCopies(current.size(), null));
        }

        /** Whether {@code candidate} can replace the target at {@code index}. */
        boolean offers(int index, UUID candidate) {
            if (candidate.equals(current.get(index)) || !legality.allowsAt(index, candidate)) {
                return false;
            }
            List<UUID> targets = new ArrayList<>(current);
            targets.set(index, candidate);
            return hasCompletion(targets, index + 1);
        }

        /**
         * Whether the target at {@code index} can stay and the later positions still be chosen so that the targets
         * are distinct where they must differ. Only distinctness is judged: the targets as they first stood always
         * meet it, so keeping is refused only to finish a change the player already made.
         */
        boolean canKeep(int index) {
            return distinctCompletion(current, index + 1) != null;
        }

        private boolean hasCompletion(List<UUID> targets, int from) {
            if (legality.allowsTogether(targets)) {
                return true;
            }
            List<UUID> matched = distinctCompletion(targets, from);
            if (matched == null) {
                return false;
            }
            return legality.allowsTogether(matched)
                    || searchCompletion(targets, from, new int[]{MAX_CONSTRAINT_SEARCH_LISTS});
        }

        /**
         * A completion of {@code targets} from {@code from} on whose targets differ in every distinct scope, keeping
         * targets where it can, or {@code null} when none exists. Each scope is a bipartite matching of its later
         * positions to their options, minus the targets its settled positions hold.
         */
        private List<UUID> distinctCompletion(List<UUID> targets, int from) {
            List<UUID> completion = new ArrayList<>(targets);
            java.util.Map<Integer, Set<UUID>> settled = new java.util.HashMap<>();
            for (int index = 0; index < Math.min(from, targets.size()); index++) {
                int scope = legality.distinctScope(index);
                if (scope != MultiSpellTargetLegality.NO_DISTINCT_SCOPE
                        && !settled.computeIfAbsent(scope, ignored -> new java.util.HashSet<>())
                        .add(targets.get(index))) {
                    return null;
                }
            }
            java.util.Map<Integer, List<Integer>> open = new java.util.LinkedHashMap<>();
            for (int index = from; index < targets.size(); index++) {
                int scope = legality.distinctScope(index);
                if (scope != MultiSpellTargetLegality.NO_DISTINCT_SCOPE) {
                    open.computeIfAbsent(scope, ignored -> new ArrayList<>()).add(index);
                }
            }
            for (var scope : open.entrySet()) {
                Set<UUID> taken = settled.getOrDefault(scope.getKey(), Set.of());
                java.util.Map<UUID, Integer> holder = new java.util.HashMap<>();
                for (int index : scope.getValue()) {
                    if (!augment(index, taken, holder, new java.util.HashSet<>())) {
                        return null;
                    }
                }
                holder.forEach((target, index) -> completion.set(index, target));
            }
            return completion;
        }

        /** Kuhn's augmenting path: gives {@code index} an option, moving earlier holders to their other options. */
        private boolean augment(int index, Set<UUID> taken, java.util.Map<UUID, Integer> holder, Set<UUID> visited) {
            for (UUID option : options(index)) {
                if (taken.contains(option) || !visited.add(option)) {
                    continue;
                }
                Integer previous = holder.get(option);
                if (previous == null || augment(previous, taken, holder, visited)) {
                    holder.put(option, index);
                    return true;
                }
            }
            return false;
        }

        private boolean searchCompletion(List<UUID> targets, int index, int[] listsLeft) {
            if (listsLeft[0] <= 0) {
                return false;
            }
            if (index == targets.size()) {
                listsLeft[0]--;
                return legality.allowsTogether(targets);
            }
            UUID original = targets.get(index);
            for (UUID option : options(index)) {
                if (collidesWithEarlier(targets, index, option)) {
                    continue;
                }
                targets.set(index, option);
                boolean found = searchCompletion(targets, index + 1, listsLeft);
                targets.set(index, original);
                if (found) {
                    return true;
                }
                if (listsLeft[0] <= 0) {
                    return false;
                }
            }
            return false;
        }

        private boolean collidesWithEarlier(List<UUID> targets, int index, UUID option) {
            int scope = legality.distinctScope(index);
            if (scope == MultiSpellTargetLegality.NO_DISTINCT_SCOPE) {
                return false;
            }
            for (int earlier = 0; earlier < index; earlier++) {
                if (legality.distinctScope(earlier) == scope && targets.get(earlier).equals(option)) {
                    return true;
                }
            }
            return false;
        }

        /** The targets {@code index} can hold: its current target first, then each target legal there on its own. */
        private List<UUID> options(int index) {
            List<UUID> cached = options.get(index);
            if (cached != null) {
                return cached;
            }
            List<UUID> found = new ArrayList<>();
            found.add(current.get(index));
            for (UUID candidate : candidates) {
                if (!candidate.equals(current.get(index)) && legality.allowsAt(index, candidate)) {
                    found.add(candidate);
                }
            }
            options.set(index, found);
            return found;
        }
    }
}
