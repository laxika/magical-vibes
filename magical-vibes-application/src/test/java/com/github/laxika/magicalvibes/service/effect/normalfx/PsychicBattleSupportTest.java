package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PsychicBattleRetargetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.MultiSpellTargetLegality;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.github.laxika.magicalvibes.testutil.AskedChoices.lastPermanentChoiceContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PsychicBattleSupportTest {

    @Mock private TargetLegalityService targetLegalityService;
    @Mock private PlayerInputService playerInputService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private GameQueryService gameQueryService;
    @InjectMocks private PsychicBattleSupport sut;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        lenient().when(gameQueryService.withQueryScope(eq(gd), any())).thenAnswer(
                invocation -> ((Supplier<?>) invocation.getArgument(1)).get());
        lenient().when(gameQueryService.choosablePermanentIds(eq(gd), any())).thenAnswer(
                invocation -> new ArrayList<>(invocation.<java.util.Collection<UUID>>getArgument(1)));
    }

    private UUID addPermanent() {
        Card card = new Card();
        card.setName("Permanent");
        card.setType(CardType.CREATURE);
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(player2Id).add(permanent);
        return permanent.getId();
    }

    /** A sorcery with one single-target group per target, its targets declared as {@code targets}. */
    private StackEntry groupSpell(List<UUID> targets) {
        Card card = new Card();
        card.setName("Group Spell");
        card.setType(CardType.SORCERY);
        for (int i = 0; i < targets.size(); i++) {
            card.target(1, 1);
        }
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, player1Id, "Group Spell", List.of(), 0, null,
                null, Map.of(), Zone.BATTLEFIELD, List.of(), new ArrayList<>(targets));
    }

    /**
     * Mocks the spell's legality: position {@code i} accepts only {@code allowed.get(i)}, every target must differ
     * and the whole list must also pass {@code extra}.
     */
    private void legality(List<Set<UUID>> allowed, Predicate<List<UUID>> extra) {
        int[] scopes = new int[allowed.size()];
        when(targetLegalityService.newTargetLegality(eq(gd), any()))
                .thenReturn(new MultiSpellTargetLegality(
                        (position, target) -> allowed.get(position).contains(target),
                        targets -> new HashSet<>(targets).size() == targets.size() && extra.test(targets),
                        scopes));
    }

    @Test
    @DisplayName("A new target is the object its card is now, not an earlier one that left its graveyard or exile")
    void newTargetIsTheCurrentObjectOfItsCard() {
        UUID returned = UUID.randomUUID();
        gd.graveyardEntryVersions.put(returned, 1L);
        gd.exileEntryVersions.put(returned, 1L);
        StackEntry entry = groupSpell(List.of(returned));
        gd.recordCardStays(entry);
        gd.graveyardEntryVersions.put(returned, 2L);
        gd.exileEntryVersions.put(returned, 2L);
        assertThat(entry.isTargetCardSameGraveyardObject(returned, 2L)).isFalse();
        assertThat(entry.isSameExiledObject(returned, 2L)).isFalse();
        sut.replaceTarget(gd, entry, 0, addPermanent());

        sut.replaceTarget(gd, entry, 0, returned);

        assertThat(entry.isTargetCardSameGraveyardObject(returned, 2L)).isTrue();
        assertThat(entry.isSameExiledObject(returned, 2L)).isTrue();
        assertThat(entry.isTargetCardSameGraveyardObject(returned, 3L)).isFalse();
        assertThat(entry.isSameExiledObject(returned, 3L)).isFalse();
    }

    @Test
    @DisplayName("A target card that left its zone and came back is offered as another target (CR 400.7)")
    void offersTheReturnedTargetCard() {
        Card card = new Card();
        card.setName("Returned");
        card.setType(CardType.CREATURE);
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>(List.of(card))));
        UUID other = addPermanent();
        StackEntry entry = groupSpell(List.of(card.getId(), other));
        entry.setTargetCardIds(List.of(card.getId()));
        legality(List.of(Set.of(card.getId()), Set.of(other)), targets -> true);

        assertThat(sut.collectLegalAlternatives(gd, entry, 0)).isEmpty();
        when(targetLegalityService.isReturnedToItsZone(gd, entry, card.getId())).thenReturn(true);

        assertThat(sut.collectLegalAlternatives(gd, entry, 0)).containsExactly(card.getId());
        assertThat(sut.collectAllChangeAlternatives(gd, entry, List.of())).isEmpty();
        when(targetLegalityService.isReturnedToItsZone(gd, entry, other)).thenReturn(true);
        assertThat(sut.collectAllChangeAlternatives(gd, entry, List.of())).containsExactly(card.getId());
    }

    @Nested
    @DisplayName("collectLegalAlternatives for a target-group spell")
    class GroupAlternatives {

        @Test
        @DisplayName("Offers a new target that only rotating the next two targets makes legal")
        void offersTargetNeedingThreeWayRotation() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID z = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y, z));
            legality(List.of(Set.of(x, y), Set.of(y, z), Set.of(z, x)), targets -> true);

            assertThat(sut.collectLegalAlternatives(gd, entry, 0)).containsExactly(y);
        }

        @Test
        @DisplayName("Offers new targets while an unchanged target has become illegal")
        void offersNewTargetsBesideAnIllegalUnchangedTarget() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(x, w), Set.of()), targets -> true);

            assertThat(sut.collectLegalAlternatives(gd, entry, 0)).containsExactly(w);
        }

        @Test
        @DisplayName("Withholds a new target whose displaced target has nowhere legal to go")
        void withholdsTargetWithoutDistinctCompletion() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(x, y), Set.of(y)), targets -> true);

            assertThat(sut.collectLegalAlternatives(gd, entry, 0)).isEmpty();
        }

        @Test
        @DisplayName("Offers a new target when a later change is needed only for a constraint between targets")
        void searchesPastTheMatchingForOtherConstraints() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID v = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            // The two targets must be a pair: x with y, or w with v.
            legality(List.of(Set.of(x, w), Set.of(y, v)), targets ->
                    targets.equals(List.of(x, y)) || targets.equals(List.of(w, v)));

            assertThat(sut.collectLegalAlternatives(gd, entry, 0)).containsExactly(w);
        }
    }

    @Nested
    @DisplayName("mustChangeTarget")
    class MustChangeTarget {

        @Test
        @DisplayName("Requires the second half of a swap to change")
        void requiresSecondHalfOfSwap() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            StackEntry entry = groupSpell(List.of(y, y));
            legality(List.of(Set.of(x, y), Set.of(x, y)), targets -> true);

            assertThat(sut.mustChangeTarget(gd, entry, 1, List.of(x, y))).isTrue();
        }

        @Test
        @DisplayName("Lets every target stay before any change was made, even an illegal one")
        void letsUnchangedTargetsStay() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(), Set.of()), targets -> false);

            assertThat(sut.mustChangeTarget(gd, entry, 0, null)).isFalse();
            assertThat(sut.mustChangeTarget(gd, entry, 1, null)).isFalse();
        }

        @Test
        @DisplayName("Requires the second change when the first change broke a constraint between the targets")
        void requiresChangeThatRepairsAConstraintTheFirstChangeBroke() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID v = addPermanent();
            StackEntry entry = groupSpell(List.of(w, y));
            legality(List.of(Set.of(x, w), Set.of(y, v)), pairs(x, y, w, v));

            assertThat(sut.mustChangeTarget(gd, entry, 1, List.of(x, y))).isTrue();
            assertThat(sut.collectLegalAlternatives(gd, entry, 1, List.of(x, y))).containsExactly(v);
        }

        @Test
        @DisplayName("Lets a later target stay when the first change keeps the targets legal together")
        void letsTargetStayWhenTheChangeKeepsTheConstraint() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID v = addPermanent();
            StackEntry entry = groupSpell(List.of(w, y));
            legality(List.of(Set.of(x, w), Set.of(y, v)), targets -> !targets.equals(List.of(w, v)));

            assertThat(sut.mustChangeTarget(gd, entry, 1, List.of(x, y))).isFalse();
        }

        @Test
        @DisplayName("Lets a target stay when it has no legal new target to change to")
        void letsTargetWithoutAlternativesStay() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            StackEntry entry = groupSpell(List.of(w, y));
            legality(List.of(Set.of(x, w), Set.of(y)), targets -> targets.equals(List.of(x, y)));

            assertThat(sut.mustChangeTarget(gd, entry, 1, List.of(x, y))).isFalse();
        }
    }

    @Nested
    @DisplayName("Remembering the targets a sequence started with")
    class StartTargets {

        @Test
        @DisplayName("Offers only changes that meet a constraint the starting targets already break")
        void offersOnlyRepairsWhenTheStartBreaksAConstraint() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID u = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(x, w, u), Set.of(y)), targets -> targets.equals(List.of(u, y)));

            assertThat(sut.collectLegalAlternatives(gd, entry, 0)).containsExactly(u);
            assertThat(sut.mustChangeTarget(gd, entry, 1, null)).isFalse();
        }

        @Test
        @DisplayName("Carries the starting targets into the prompt for the next target")
        void queuesNextPromptWithTheStartingTargets() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID v = addPermanent();
            StackEntry entry = groupSpell(List.of(w, y));
            gd.stack.add(entry);
            legality(List.of(Set.of(x, w), Set.of(y, v)), pairs(x, y, w, v));

            boolean queued = sut.queueNextChoice(gd, new Card(), player1Id, entry.getTargetableId(), 1,
                    List.of(x, y));

            assertThat(queued).isTrue();
            assertThat(gd.pendingMayAbilities.getFirst().effects()).containsExactly(
                    new PsychicBattleRetargetEffect(entry.getTargetableId(), 1, List.of(x, y)));
        }

        @Test
        @DisplayName("Starts a sequence with the targets as they stand")
        void startsSequenceWithTheCurrentTargets() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(x, w), Set.of(y)), targets -> true);

            PendingMayAbility prompt = sut.nextChoicePrompt(gd, new Card(), player1Id, entry);

            assertThat(prompt.effects()).containsExactly(
                    new PsychicBattleRetargetEffect(entry.getTargetableId(), 0, List.of(x, y)));
        }

        @Test
        @DisplayName("Offers only the changes the constraint needs in the choose-each-target prompt")
        void chooseEachTargetPromptLeavesOutKeepingWhenAChangeIsNeeded() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID v = addPermanent();
            StackEntry entry = groupSpell(List.of(w, y));
            legality(List.of(Set.of(x, w), Set.of(y, v)), pairs(x, y, w, v));

            boolean started = sut.beginEachTargetChoice(gd, entry, player1Id, 1, List.of(x, y));

            assertThat(started).isTrue();
            verify(playerInputService).beginAnyTargetChoice(eq(gd), eq(player1Id), eq(List.of(v)), eq(List.of()),
                    any(), any(GameText.class));
            assertThat(lastPermanentChoiceContext(playerInputService)).isEqualTo(
                    PermanentChoiceContext.SpellRetarget.eachTarget(entry.getTargetableId(), 1, player1Id,
                            List.of(x, y)));
        }
    }

    @Nested
    @DisplayName("A pairwise constraint the unchanged targets already break")
    class PairwiseConstraint {

        @Test
        @DisplayName("Offers a new target that clashes with no other target beside two unchanged targets that clash")
        void offersChangeBesideAnUnchangedClash() {
            UUID a = addPermanent();
            UUID b = addPermanent();
            UUID c = addPermanent();
            UUID clashesWithA = addPermanent();
            UUID clashesWithNone = addPermanent();
            StackEntry entry = groupSpell(List.of(a, b, c));
            pairLegality(List.of(Set.of(a), Set.of(b), Set.of(c, clashesWithA, clashesWithNone)),
                    Set.of(Set.of(a, b), Set.of(a, clashesWithA)));

            assertThat(sut.collectLegalAlternatives(gd, entry, 2)).containsExactly(clashesWithNone);
        }

        @Test
        @DisplayName("Lets a later target stay when the earlier change clashes with no target")
        void letsTargetStayBesideAnUnchangedClash() {
            UUID a = addPermanent();
            UUID b = addPermanent();
            UUID c = addPermanent();
            UUID d = addPermanent();
            StackEntry entry = groupSpell(List.of(d, b, c));
            pairLegality(List.of(Set.of(a, d), Set.of(b), Set.of(c)), Set.of(Set.of(b, c)));

            assertThat(sut.mustChangeTarget(gd, entry, 1, List.of(a, b, c))).isFalse();
            assertThat(sut.mustChangeTarget(gd, entry, 2, List.of(a, b, c))).isFalse();
        }
    }

    @Nested
    @DisplayName("collectAllChangeAlternatives")
    class AllChange {

        @Test
        @DisplayName("Offers a first new target only when the other target can change too")
        void offersFirstTargetOnlyWhenEveryTargetCanChange() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            UUID w = addPermanent();
            UUID v = addPermanent();
            UUID u = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(x, w, u), Set.of(y, v)), targets -> targets.equals(List.of(x, y))
                    || targets.equals(List.of(w, v)) || targets.equals(List.of(u, y)));

            assertThat(sut.collectLegalAlternatives(gd, entry, 0)).containsExactlyInAnyOrder(w, u);
            assertThat(sut.collectAllChangeAlternatives(gd, entry, List.of())).containsExactly(w);
            assertThat(sut.collectAllChangeAlternatives(gd, entry, List.of(w))).containsExactly(v);
        }

        @Test
        @DisplayName("Lets a target take another target's place when that target changes too")
        void allowsSwapWhenEveryTargetChanges() {
            UUID x = addPermanent();
            UUID y = addPermanent();
            StackEntry entry = groupSpell(List.of(x, y));
            legality(List.of(Set.of(x, y), Set.of(x, y)), targets -> true);

            assertThat(sut.collectAllChangeAlternatives(gd, entry, List.of())).containsExactly(y);
            assertThat(sut.collectAllChangeAlternatives(gd, entry, List.of(y))).containsExactly(x);
        }
    }

    /**
     * Mocks the spell's legality with a pairwise constraint: position {@code i} accepts only {@code allowed.get(i)},
     * every target must differ, and no two targets may form one of the {@code clashes}.
     */
    private void pairLegality(List<Set<UUID>> allowed, Set<Set<UUID>> clashes) {
        when(targetLegalityService.newTargetLegality(eq(gd), any()))
                .thenReturn(new MultiSpellTargetLegality(
                        (position, target) -> allowed.get(position).contains(target),
                        targets -> new HashSet<>(targets).size() == targets.size(),
                        (first, firstTarget, second, secondTarget) ->
                                !clashes.contains(Set.of(firstTarget, secondTarget)),
                        new int[allowed.size()]));
    }

    /** A constraint met only by the pairs {@code a}/{@code b} and {@code c}/{@code d}. */
    private static Predicate<List<UUID>> pairs(UUID a, UUID b, UUID c, UUID d) {
        return targets -> targets.equals(List.of(a, b)) || targets.equals(List.of(c, d));
    }
}
