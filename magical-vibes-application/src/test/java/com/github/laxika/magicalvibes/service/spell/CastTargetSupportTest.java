package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceSpellHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService.TargetGroupBounds;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static com.github.laxika.magicalvibes.testutil.AskedChoices.lastPermanentChoiceContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CastTargetSupportTest {

    private static final UUID PLAYER1_ID = UUID.randomUUID();
    private static final UUID PLAYER2_ID = UUID.randomUUID();

    @Mock private GameQueryService gameQueryService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private ValidTargetService validTargetService;
    @Mock private PlayerInputService playerInputService;
    @Mock private PermanentChoiceSpellHandlerService permanentChoiceSpellHandlerService;

    private CastTargetSupport support;
    private GameData gd;
    private Permanent firstCreature;
    private Permanent secondCreature;

    @BeforeEach
    void setUp() {
        support = new CastTargetSupport(gameQueryService, targetLegalityService, predicateEvaluationService, validTargetService);
        ReflectionTestUtils.setField(support, "playerInputService", playerInputService);
        ReflectionTestUtils.setField(support, "permanentChoiceSpellHandlerService", permanentChoiceSpellHandlerService);

        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Alice");
        gd.playerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.orderedPlayerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerGraveyards.put(PLAYER1_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER2_ID, new ArrayList<>());
        firstCreature = new Permanent(creatureCard("First"));
        secondCreature = new Permanent(creatureCard("Second"));
        gd.playerBattlefields.put(PLAYER1_ID, new ArrayList<>(List.of(firstCreature)));
        gd.playerBattlefields.put(PLAYER2_ID, new ArrayList<>(List.of(secondCreature)));

        lenient().when(gameQueryService.withQueryScope(eq(gd), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.choosablePermanentIds(eq(gd), any()))
                .thenAnswer(invocation -> new ArrayList<>(invocation.<java.util.Collection<UUID>>getArgument(1)));
        lenient().when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
            UUID id = invocation.getArgument(1);
            return id.equals(firstCreature.getId()) ? firstCreature
                    : id.equals(secondCreature.getId()) ? secondCreature : null;
        });
        // Only the creatures are legal targets, each at most once.
        Set<UUID> creatures = Set.of(firstCreature.getId(), secondCreature.getId());
        lenient().when(targetLegalityService.allowsTargetsChosenSoFar(eq(gd), any(), anyList(), anyList(), any(),
                anyInt(), anyBoolean(), anyList())).thenAnswer(invocation -> {
            List<UUID> targets = invocation.getArgument(2);
            return creatures.containsAll(targets) && new HashSet<>(targets).size() == targets.size();
        });
    }

    @Nested
    @DisplayName("A spell that takes one target")
    class OneTarget {

        @Test
        @DisplayName("keeps its cast's own one-target choice")
        void keepsItsOwnChoice() {
            Card sorcery = spell(CardType.SORCERY);
            bounds(sorcery, new TargetGroupBounds(0, 1, 1));
            PermanentChoiceContext castChoice = castChoice(sorcery);
            List<UUID> candidates = List.of(firstCreature.getId());

            assertThat(support.castableTargets(gd, sorcery, List.of(), PLAYER1_ID, 0, false, candidates))
                    .isSameAs(candidates);
            support.begin(gd, PLAYER1_ID, castChoice, sorcery, List.of(), 0, false, candidates, "Choose.");

            assertThat(lastPermanentChoiceContext(playerInputService)).isEqualTo(castChoice);
            verify(playerInputService).beginPermanentChoice(gd, PLAYER1_ID, candidates, castChoice, "Choose.");
        }

        @Test
        @DisplayName("is asked with a choice that may be left empty when that target is optional (CR 601.2c)")
        void optionalTargetMayBeDeclined() {
            Card sorcery = spell(CardType.SORCERY);
            sorcery.target(0, 1);
            bounds(sorcery, new TargetGroupBounds(0, 0, 1));

            support.begin(gd, PLAYER1_ID, castChoice(sorcery), sorcery, List.of(), 0, false,
                    List.of(firstCreature.getId()), "Choose.");

            ArgumentCaptor<MultiPermanentChoiceContext> context =
                    ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentOrPlayerChoice(eq(gd), eq(PLAYER1_ID),
                    eq(List.of(firstCreature.getId())), eq(List.of()), eq(List.of()), eq(1), context.capture(),
                    eq("Choose up to 1 target for Spell."));
            MultiPermanentChoiceContext.FreeCastTargetGroup group =
                    (MultiPermanentChoiceContext.FreeCastTargetGroup) context.getValue();
            support.validateGroupAnswer(gd, group, List.of());
            support.answerGroup(gd, group, List.of());

            ArgumentCaptor<PermanentChoiceContext.FreeCastTargets> done =
                    ArgumentCaptor.forClass(PermanentChoiceContext.FreeCastTargets.class);
            verify(permanentChoiceSpellHandlerService).completeFreeCastTargets(eq(gd), done.capture());
            assertThat(done.getValue().chosenTargets()).isEmpty();
            assertThat(done.getValue().groupSizes()).containsExactly(0);
        }

        @Test
        @DisplayName("has legal targets without a candidate only when that target is optional")
        void legalWithoutCandidatesOnlyWhenOptional() {
            Card optional = spell(CardType.SORCERY);
            optional.target(0, 1);
            bounds(optional, new TargetGroupBounds(0, 0, 1));
            Card required = spell(CardType.SORCERY);
            required.target(1, 1);
            bounds(required, new TargetGroupBounds(0, 1, 1));

            assertThat(support.hasLegalTargets(gd, optional, List.of(), PLAYER1_ID, 0, false, List::of)).isTrue();
            assertThat(support.hasLegalTargets(gd, required, List.of(), PLAYER1_ID, 0, false, List::of)).isFalse();
            assertThat(support.hasLegalTargets(gd, required, List.of(), PLAYER1_ID, 0, false,
                    () -> List.of(firstCreature.getId()))).isTrue();
        }

        @Test
        @DisplayName("is cast with no target unasked only when an optional target has nothing to choose or X is 0")
        void choosesNoTargetsUnasked() {
            Card sorcery = spell(CardType.SORCERY);
            sorcery.target(0, 1);
            bounds(sorcery, new TargetGroupBounds(0, 0, 1));
            List<UUID> candidates = List.of(firstCreature.getId());

            assertThat(support.choosesNoTargets(gd, sorcery, List.of(), PLAYER1_ID, 0, false, List.of())).isTrue();
            assertThat(support.choosesNoTargets(gd, sorcery, List.of(), PLAYER1_ID, 0, false, candidates)).isFalse();
            bounds(sorcery, new TargetGroupBounds(0, 0, 0));
            assertThat(support.choosesNoTargets(gd, sorcery, List.of(), PLAYER1_ID, 0, false, candidates)).isTrue();
            bounds(sorcery, new TargetGroupBounds(0, 1, 1));
            assertThat(support.choosesNoTargets(gd, sorcery, List.of(), PLAYER1_ID, 0, false, List.of())).isFalse();
        }

        @Test
        @DisplayName("never offers the card being cast, though it is still in the graveyard it is cast from")
        void neverOffersTheCardBeingCast() {
            Card sorcery = spell(CardType.SORCERY);
            bounds(sorcery, new TargetGroupBounds(0, 1, 1));

            assertThat(support.castableTargets(gd, sorcery, List.of(), PLAYER1_ID, 0, false,
                    List.of(sorcery.getId(), firstCreature.getId()))).containsExactly(firstCreature.getId());
        }

        @Test
        @DisplayName("is how a permanent spell is asked, whatever its abilities' target groups")
        void permanentSpellTakesOneTarget() {
            Card creature = creatureCard("Creature");

            assertThat(support.takesSeveralTargets(gd, creature, PLAYER1_ID, 0, false)).isFalse();
        }
    }

    @Nested
    @DisplayName("A group of a fixed number of targets")
    class FixedGroup {

        @Test
        @DisplayName("is asked one target at a time and completes the cast with every target")
        void asksOneAtATime() {
            Card instant = spell(CardType.INSTANT);
            bounds(instant, new TargetGroupBounds(0, 2, 2));
            PermanentChoiceContext castChoice = castChoice(instant);

            support.begin(gd, PLAYER1_ID, castChoice, instant, List.of(), 0, true, List.of(), "Choose.");

            PermanentChoiceContext.FreeCastTargets first = askedTargets();
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID),
                    eq(List.of(firstCreature.getId(), secondCreature.getId())), any(), eq("Choose a target for Spell."));
            support.answerTarget(gd, firstCreature.getId(), first);
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID),
                    eq(List.of(secondCreature.getId())), any(), eq("Choose a target for Spell."));
            support.answerTarget(gd, secondCreature.getId(), askedTargets());

            ArgumentCaptor<PermanentChoiceContext.FreeCastTargets> done =
                    ArgumentCaptor.forClass(PermanentChoiceContext.FreeCastTargets.class);
            verify(permanentChoiceSpellHandlerService).completeFreeCastTargets(eq(gd), done.capture());
            assertThat(done.getValue().castChoice()).isEqualTo(castChoice);
            assertThat(done.getValue().chosenTargets()).containsExactly(firstCreature.getId(), secondCreature.getId());
            assertThat(done.getValue().groupSizes()).containsExactly(2);
            assertThat(done.getValue().kicked()).isTrue();
        }

        @Test
        @DisplayName("that can't be given its targets leaves the spell without castable targets")
        void tooFewTargetsMeansNoCast() {
            Card instant = spell(CardType.INSTANT);
            bounds(instant, new TargetGroupBounds(0, 3, 3));

            assertThat(support.castableTargets(gd, instant, List.of(), PLAYER1_ID, 0, false,
                    List.of(firstCreature.getId()))).isEmpty();
            assertThat(support.hasLegalTargets(gd, instant, List.of(), PLAYER1_ID, 0, false,
                    () -> List.of(firstCreature.getId()))).isFalse();
        }

        @Test
        @DisplayName("is judged by its own targets though an optional group before it has none to choose")
        void optionalGroupWithoutTargetsDoesNotStopTheCast() {
            Card instant = spell(CardType.INSTANT);
            bounds(instant, new TargetGroupBounds(0, 0, 1), new TargetGroupBounds(1, 1, 1));
            // Only the second group has a legal target.
            lenient().when(targetLegalityService.allowsTargetsChosenSoFar(eq(gd), any(), anyList(), anyList(), any(),
                    anyInt(), anyBoolean(), anyList())).thenAnswer(invocation ->
                    invocation.<List<Integer>>getArgument(3).getFirst() == 0
                            && List.of(firstCreature.getId()).containsAll(invocation.<List<UUID>>getArgument(2)));

            assertThat(support.hasLegalTargets(gd, instant, List.of(), PLAYER1_ID, 0, false, List::of)).isTrue();
        }
    }

    @Nested
    @DisplayName("A group whose number of targets may vary")
    class VariableGroup {

        @Test
        @DisplayName("is asked as one choice of between its least and most targets")
        void asksTheWholeGroup() {
            Card sorcery = spell(CardType.SORCERY);
            bounds(sorcery, new TargetGroupBounds(0, 1, 2));

            support.begin(gd, PLAYER1_ID, castChoice(sorcery), sorcery, List.of(), 0, false, List.of(),
                    "Choose.");

            ArgumentCaptor<MultiPermanentChoiceContext> context =
                    ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentOrPlayerChoice(eq(gd), eq(PLAYER1_ID),
                    eq(List.of(firstCreature.getId(), secondCreature.getId())), eq(List.of()), eq(List.of()),
                    eq(2), context.capture(), eq("Choose 1 to 2 targets for Spell."));
            assertThat(context.getValue()).isInstanceOf(MultiPermanentChoiceContext.FreeCastTargetGroup.class);
            assertThat(((MultiPermanentChoiceContext.FreeCastTargetGroup) context.getValue()).minTargets())
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("may be left empty when it is the spell's only one, the groups after it being other abilities'")
        void asksTheOnlyOptionalGroupOfTheSpell() {
            Card sorcery = spell(CardType.SORCERY);
            sorcery.target(null, 0, 1);
            sorcery.target(null);
            bounds(sorcery, new TargetGroupBounds(0, 0, 1), new TargetGroupBounds(1, 0, 0));

            support.begin(gd, PLAYER1_ID, castChoice(sorcery), sorcery, List.of(), 0, false,
                    List.of(firstCreature.getId()), "Choose.");

            verify(playerInputService).beginMultiPermanentOrPlayerChoice(eq(gd), eq(PLAYER1_ID),
                    eq(List.of(firstCreature.getId())), eq(List.of()), eq(List.of()), eq(1),
                    any(MultiPermanentChoiceContext.FreeCastTargetGroup.class),
                    eq("Choose up to 1 target for Spell."));
        }

        @Test
        @DisplayName("refuses an answer with fewer targets than its least number")
        void refusesTooFewTargets() {
            MultiPermanentChoiceContext.FreeCastTargetGroup group = group(1);

            assertThatThrownBy(() -> support.validateGroupAnswer(gd, group, List.of()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("refuses targets that can't be chosen together")
        void refusesIllegalTargets() {
            MultiPermanentChoiceContext.FreeCastTargetGroup group = group(1);

            assertThatThrownBy(() -> support.validateGroupAnswer(gd, group,
                    List.of(firstCreature.getId(), PLAYER2_ID)))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("refuses targets that leave out a player the spell takes a target for (CR 601.2c)")
        void refusesTargetsLeavingAPlayerOut() {
            MultiPermanentChoiceContext.FreeCastTargetGroup group = group(1);
            group.progress().card().setMultiTargetConstraint(MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE);
            when(targetLegalityService.controllerOfTarget(gd, firstCreature.getId())).thenReturn(PLAYER1_ID);
            when(targetLegalityService.controllerOfTarget(gd, secondCreature.getId())).thenReturn(PLAYER2_ID);

            assertThatThrownBy(() -> support.validateGroupAnswer(gd, group, List.of(firstCreature.getId())))
                    .isInstanceOf(IllegalStateException.class);
            assertThatCode(() -> support.validateGroupAnswer(gd, group,
                    List.of(firstCreature.getId(), secondCreature.getId()))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("completes the cast with the targets chosen and the group's size")
        void completesWithTheGroup() {
            MultiPermanentChoiceContext.FreeCastTargetGroup group = group(1);

            support.validateGroupAnswer(gd, group, List.of(secondCreature.getId()));
            support.answerGroup(gd, group, List.of(secondCreature.getId()));

            ArgumentCaptor<PermanentChoiceContext.FreeCastTargets> done =
                    ArgumentCaptor.forClass(PermanentChoiceContext.FreeCastTargets.class);
            verify(permanentChoiceSpellHandlerService).completeFreeCastTargets(eq(gd), done.capture());
            assertThat(done.getValue().chosenTargets()).containsExactly(secondCreature.getId());
            assertThat(done.getValue().groupSizes()).containsExactly(1);
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), anyList(), any(), any(String.class));
        }

        private MultiPermanentChoiceContext.FreeCastTargetGroup group(int minTargets) {
            Card sorcery = spell(CardType.SORCERY);
            bounds(sorcery, new TargetGroupBounds(0, 1, 2));
            return new MultiPermanentChoiceContext.FreeCastTargetGroup(new PermanentChoiceContext.FreeCastTargets(
                    castChoice(sorcery), sorcery, PLAYER1_ID, List.of(), 0, false, List.of(), List.of()),
                    minTargets);
        }
    }

    @Nested
    @DisplayName("A target that leaves none for a later group")
    class DeadEndTarget {

        @Test
        @DisplayName("doesn't stop the cast while another choice completes it, and isn't offered (CR 601.2c)")
        void isPassedOver() {
            Card instant = spell(CardType.INSTANT);
            bounds(instant, new TargetGroupBounds(0, 1, 1), new TargetGroupBounds(1, 1, 1));
            allowOnly(List.of(PLAYER1_ID), List.of(PLAYER2_ID), List.of(PLAYER2_ID, secondCreature.getId()));

            assertThat(support.hasLegalTargets(gd, instant, List.of(), PLAYER1_ID, 0, false, List::of)).isTrue();
            assertThat(support.castableTargets(gd, instant, List.of(), PLAYER1_ID, 0, false, List.of()))
                    .containsExactly(PLAYER2_ID);
            support.begin(gd, PLAYER1_ID, castChoice(instant), instant, List.of(), 0, false, List.of(), "Choose.");
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), eq(List.of(PLAYER2_ID)), any(),
                    eq("Choose a target for Spell."));
        }

        @Test
        @DisplayName("leaves the spell without legal targets when every choice is one")
        void everyChoiceIsADeadEnd() {
            Card instant = spell(CardType.INSTANT);
            bounds(instant, new TargetGroupBounds(0, 1, 1), new TargetGroupBounds(1, 1, 1));
            allowOnly(List.of(PLAYER1_ID), List.of(PLAYER2_ID));

            assertThat(support.hasLegalTargets(gd, instant, List.of(), PLAYER1_ID, 0, false, List::of)).isFalse();
            assertThat(support.castableTargets(gd, instant, List.of(), PLAYER1_ID, 0, false, List.of())).isEmpty();
        }

        @Test
        @DisplayName("is refused in the answer to a group whose number of targets may vary")
        void isRefusedInAGroupAnswer() {
            Card instant = spell(CardType.INSTANT);
            bounds(instant, new TargetGroupBounds(0, 1, 2), new TargetGroupBounds(1, 1, 1));
            MultiPermanentChoiceContext.FreeCastTargetGroup group = new MultiPermanentChoiceContext.FreeCastTargetGroup(
                    new PermanentChoiceContext.FreeCastTargets(castChoice(instant), instant, PLAYER1_ID, List.of(), 0,
                            false, List.of(), List.of()), 1);

            // Both creatures together leave the second group none.
            assertThatThrownBy(() -> support.validateGroupAnswer(gd, group,
                    List.of(firstCreature.getId(), secondCreature.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Those targets leave no legal target for the rest of the spell");
            support.validateGroupAnswer(gd, group, List.of(firstCreature.getId()));
        }

        @SafeVarargs
        private void allowOnly(List<UUID>... legal) {
            lenient().when(targetLegalityService.allowsTargetsChosenSoFar(eq(gd), any(), anyList(), anyList(), any(),
                    anyInt(), anyBoolean(), anyList()))
                    .thenAnswer(invocation -> List.of(legal).contains(invocation.<List<UUID>>getArgument(2)));
        }
    }

    private PermanentChoiceContext.FreeCastTargets askedTargets() {
        PermanentChoiceContext context = lastPermanentChoiceContext(playerInputService);
        assertThat(context).isInstanceOf(PermanentChoiceContext.FreeCastTargets.class);
        return (PermanentChoiceContext.FreeCastTargets) context;
    }

    private void bounds(Card card, TargetGroupBounds... groups) {
        lenient().when(targetLegalityService.spellTargetGroupBounds(eq(gd), eq(card), any(), anyInt(), anyBoolean()))
                .thenReturn(List.of(groups));
    }

    private static PermanentChoiceContext castChoice(Card card) {
        return new PermanentChoiceContext.CastStepTargets(new GameData.SpellCastReplay(
                new com.github.laxika.magicalvibes.model.Player(PLAYER1_ID, "Alice"),
                com.github.laxika.magicalvibes.model.CastRequest.forCard(card.getId()).build(), card.getId(),
                CastSource.OWN_HAND, null, false, null));
    }

    private static Card spell(CardType type) {
        Card card = new Card();
        card.setName("Spell");
        card.setType(type);
        return card;
    }

    private static Card creatureCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }
}
