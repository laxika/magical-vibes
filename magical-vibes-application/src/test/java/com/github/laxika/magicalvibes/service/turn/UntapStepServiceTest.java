package com.github.laxika.magicalvibes.service.turn;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.GameLog;

import com.github.laxika.magicalvibes.model.effect.StaticOrbEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapWithCounterEffect;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.effect.StorageMatrixEffect;
import com.github.laxika.magicalvibes.model.effect.UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.UntapPreventionSupport;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;

@ExtendWith(MockitoExtension.class)
class UntapStepServiceTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;
    @Mock
    private ConditionEvaluationService conditionEvaluationService;

    @Mock
    private GameLogService gameLogService;
    @Mock
    private PhasingService phasingService;
    @Mock
    private PermanentRemovalService permanentRemovalService;
    @Mock
    private DayNightService dayNightService;
    @Spy
    private UntapPreventionSupport untapPreventionSupport =
            new UntapPreventionSupport(org.mockito.Mockito.mock(ConditionEvaluationService.class));

    // Real support so untapPermanent actually untaps; its trigger service is an inert mock.
    @Spy
    private TapUntapSupport tapUntapSupport =
            new TapUntapSupport(org.mockito.Mockito.mock(CreatureControlService.class));

    @InjectMocks
    private UntapStepService sut;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(gameQueryService.asTextChanged(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.<List<CardEffect>>any()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.playerBattlefields.put(player1Id, new ArrayList<>());
        gd.playerBattlefields.put(player2Id, new ArrayList<>());
        gd.playerManaPools.put(player1Id, new ManaPool());
        gd.playerManaPools.put(player2Id, new ManaPool());
        // A real subject resolver over its own query mock, which finds permanents on gd's battlefields.
        GameQueryService subjectQueries = org.mockito.Mockito.mock(GameQueryService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(sut, "subjectResolutionService",
                new SubjectResolutionService(subjectQueries, predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)));
        org.mockito.Mockito.lenient().when(subjectQueries.findPermanentById(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> gd.playerBattlefields.values().stream()
                        .flatMap(List::stream)
                        .filter(permanent -> permanent.getId().equals(invocation.getArgument(1)))
                        .findFirst()
                        .orElse(null));
        org.mockito.Mockito.lenient().when(subjectQueries.findPermanentController(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> gd.findControllerOf((UUID) invocation.getArgument(1)));
        // A set with no filter of its own ("every permanent you control") matches everything.
        org.mockito.Mockito.lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                        any(Permanent.class), org.mockito.ArgumentMatchers.isA(PermanentTruePredicate.class),
                        any(FilterContext.class)))
                .thenReturn(true);
        org.mockito.Mockito.lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                        any(GameData.class), any(Permanent.class),
                        org.mockito.ArgumentMatchers.isA(PermanentTruePredicate.class)))
                .thenReturn(true);
    }

    private static Card createCardWithName(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private Permanent addPermanent(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        gd.playerBattlefields.get(playerId).add(perm);
        return perm;
    }

    @Test
    void lostPrintedAbilitiesRemoveUntapLimit() {
        Card card = createCardWithName("Untap Limiter");
        card.addStaticEffect(new StaticOrbEffect());
        Permanent source = addPermanent(player1Id, card);
        for (int i = 0; i < 3; i++) {
            addPermanent(player1Id, createCardWithName("Tapped Permanent")).tap();
        }
        when(gameQueryService.hasLostPrintedAbilities(gd, source)).thenReturn(true);

        assertThat(sut.bindingUntapRestriction(gd, player1Id)).isEmpty();
    }

    @Test
    @DisplayName("A face-up plane untaps permanents on both battlefields during each player's untap step")
    void planarEffectUntapsAllPermanentsDuringEachUntapStep() {
        Card horizonBoughs = createCardWithName("Horizon Boughs");
        horizonBoughs.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(
                TurnStep.UNTAP, Subjects.allPermanents()));
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1Id;
        gd.planechase.faceUp.add(new PlanarObject(horizonBoughs, gd.nextTimestamp()));

        Permanent playerOnePermanent = addPermanent(player1Id, createCardWithName("Player One Permanent"));
        Permanent playerTwoPermanent = addPermanent(player2Id, createCardWithName("Player Two Permanent"));
        playerOnePermanent.tap();
        playerTwoPermanent.tap();

        sut.untapPermanents(gd, player1Id);

        assertThat(playerOnePermanent.isTapped()).isFalse();
        assertThat(playerTwoPermanent.isTapped()).isFalse();

        playerOnePermanent.tap();
        playerTwoPermanent.tap();
        sut.untapPermanents(gd, player2Id);

        assertThat(playerOnePermanent.isTapped()).isFalse();
        assertThat(playerTwoPermanent.isTapped()).isFalse();
        verify(gameLogService).append(gd, GameLog.text("Player2 untaps their permanents due to Horizon Boughs."));
        verify(gameLogService).append(gd, GameLog.text("Player1 untaps their permanents due to Horizon Boughs."));
    }

    @Test
    @DisplayName("A face-up plane's \"permanents you control\" untap reads the planar controller as \"you\"")
    void planarOwnSetUntapsPlanarControllersPermanents() {
        Card plane = createCardWithName("Untapping Plane");
        plane.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(TurnStep.UNTAP));
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player2Id;
        gd.planechase.faceUp.add(new PlanarObject(plane, gd.nextTimestamp()));
        Permanent planarControllers = addPermanent(player2Id, createCardWithName("Planar Controller's Permanent"));
        planarControllers.tap();

        sut.untapPermanents(gd, player1Id);

        assertThat(planarControllers.isTapped()).isFalse();
        verify(gameLogService).append(gd, GameLog.text("Player2 untaps their permanents due to Untapping Plane."));
    }

    @Test
    @DisplayName("A skipped untap step doesn't use up a \"doesn't untap during its next untap step\" effect")
    void skippedStepPreservesNextUntapRestriction() {
        Permanent permanent = addPermanent(player1Id, createCardWithName("Creature"));
        permanent.tap();
        gd.skipNextUntapSteps("Test", null, player1Id, permanent.getId(), 1, null);

        sut.untapPermanents(gd, player1Id, null, true);

        assertThat(permanent.isTapped()).isTrue();
        assertThat(gd.nextUntapStepsSkipped(permanent.getId())).isEqualTo(1);
    }

    @Test
    void matchingRestrictionSurvivesSkippedStepAndIncludesLaterPermanents() {
        var restriction = new com.github.laxika.magicalvibes.model.effect.SkipNextUntapEffect(
                com.github.laxika.magicalvibes.model.effect.Subjects.controlledBy(com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayer()), 1, true);
        gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Test", null,
                player1Id, restriction, player1Id, com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT));
        Permanent permanent = addPermanent(player1Id, createCardWithName("Later permanent"));
        permanent.tap();

        sut.untapPermanents(gd, player1Id, null, true);
        assertThat(gd.nextUntapStepRestrictions(player1Id)).extracting(fe -> fe.effect()).containsExactly(restriction);
        sut.untapPermanents(gd, player1Id);
        assertThat(permanent.isTapped()).isTrue();
        assertThat(gd.nextUntapStepRestrictions(player1Id)).isEmpty();
        sut.untapPermanents(gd, player1Id);
        assertThat(permanent.isTapped()).isFalse();
    }

    @Nested
    @DisplayName("Normal untap behavior")
    class NormalUntap {

        @Test
        @DisplayName("Untaps tapped permanents for the active player")
        void untapsTappedPermanents() {
            Permanent perm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            perm.tap();

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isFalse();
            verify(gameLogService).append(gd, GameLog.text("Player1 untaps their permanents."));
        }

        @Test
        @DisplayName("Does not untap the non-active player's permanents")
        void doesNotUntapNonActivePlayerPermanents() {
            Permanent perm = addPermanent(player2Id, createCardWithName("Grizzly Bears"));
            perm.tap();

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Clears summoning sickness")
        void clearsSummoningSickness() {
            Permanent perm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            perm.setSummoningSick(true);

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isSummoningSick()).isFalse();
        }

        @Test
        @DisplayName("Clears loyalty ability used flag")
        void clearsLoyaltyAbilityUsedFlag() {
            Permanent perm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            perm.setLoyaltyActivationsThisTurn(1);

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.getLoyaltyActivationsThisTurn()).isZero();
        }
    }

    @Nested
    @DisplayName("Doesn't untap effects")
    class DoesntUntap {

        @Test
        @DisplayName("Permanent with self-scoped DoesntUntapEffect stays tapped")
        void doesntUntapWithStaticEffect() {
            Card card = createCardWithName("Colossus of Sardia");
            card.addStaticEffect(DoesntUntapEffect.self());
            Permanent perm = addPermanent(player1Id, card);
            perm.tap();

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Permanent with DoesntUntapWithCounterEffect stays tapped while it has such a counter")
        void doesntUntapWhileCounterPresent() {
            Card card = createCardWithName("Land Cap");
            card.addStaticEffect(new DoesntUntapWithCounterEffect(CounterType.DEPLETION));
            Permanent perm = addPermanent(player1Id, card);
            perm.tap();
            perm.setCounterCount(CounterType.DEPLETION, 1);

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Permanent with DoesntUntapWithCounterEffect untaps once the counter is gone")
        void untapsWhenCounterAbsent() {
            Card card = createCardWithName("Land Cap");
            card.addStaticEffect(new DoesntUntapWithCounterEffect(CounterType.DEPLETION));
            Permanent perm = addPermanent(player1Id, card);
            perm.tap();

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Attached Aura can lock its host based on a counter on the Aura")
        void attachedAuraChecksItsOwnCounter() {
            Permanent creature = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            creature.tap();
            Card auraCard = createCardWithName("Cocoon");
            auraCard.addStaticEffect(DoesntUntapWithCounterEffect.enchanted(CounterType.PUPA));
            Permanent aura = addPermanent(player1Id, auraCard);
            aura.setAttachedTo(creature.getId());
            aura.setCounterCount(CounterType.PUPA, 1);

            sut.untapPermanents(gd, player1Id);

            assertThat(creature.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Attached Aura can lock its host based on a counter on the host")
        void attachedAuraChecksEnchantedPermanentCounter() {
            Permanent creature = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            creature.tap();
            creature.setCounterCount(CounterType.SLEEP, 1);
            Card auraCard = createCardWithName("Venarian Gold");
            auraCard.addStaticEffect(DoesntUntapWithCounterEffect.enchantedWithCounterOnEnchantedPermanent(CounterType.SLEEP));
            Permanent aura = addPermanent(player1Id, auraCard);
            aura.setAttachedTo(creature.getId());

            sut.untapPermanents(gd, player1Id);

            assertThat(creature.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Permanent with enchanted-scope DoesntUntapEffect stays tapped")
        void doesntUntapWithAttachedAuraEffect() {
            Permanent perm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            perm.tap();

            // The attached Aura's lock: an attached() DoesntUntapEffect counts, a source() one would lock the Aura.
            when(gameQueryService.hasAuraWithEffect(eq(gd), eq(perm),
                    org.mockito.ArgumentMatchers.<java.util.function.Predicate<CardEffect>>any()))
                    .thenAnswer(invocation -> invocation.<java.util.function.Predicate<CardEffect>>getArgument(2)
                            .test(DoesntUntapEffect.enchanted())
                            && !invocation.<java.util.function.Predicate<CardEffect>>getArgument(2)
                            .test(DoesntUntapEffect.self()));

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Permanent with active untap lock stays tapped")
        void staysTappedWithActiveUntapLock() {
            Permanent lockedPerm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            lockedPerm.tap();
            UUID sourceId = UUID.randomUUID();
            gd.addEffectOnPermanent("Rust Tick", sourceId, player2Id, DoesntUntapEffect.targetWhileSourceTapped(),
                    lockedPerm.getId(), Duration.WHILE_SOURCE_REMAINS_TAPPED);

            sut.untapPermanents(gd, player1Id);

            assertThat(lockedPerm.isTapped()).isTrue();
            assertThat(gd.hasFloatingEffectOnPermanent(lockedPerm.getId(), DoesntUntapEffect.class)).isTrue();
        }

        @Test
        @DisplayName("A permanent that doesn't untap during its next two untap steps stays tapped and has one left")
        void skipsUntapAndDecrementsCounter() {
            Permanent perm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            perm.tap();
            gd.skipNextUntapSteps("Test", null, player1Id, perm.getId(), 2, null);

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isTapped()).isTrue();
            assertThat(gd.nextUntapStepsSkipped(perm.getId())).isEqualTo(1);
        }

        @Test
        @DisplayName("Permanent with active on-battlefield untap lock stays tapped")
        void staysTappedWithActiveOnBattlefieldLock() {
            Permanent lockedPerm = addPermanent(player1Id, createCardWithName("Grizzly Bears"));
            lockedPerm.tap();
            UUID sourceId = UUID.randomUUID();
            gd.addEffectOnPermanent("Somnophore", sourceId, player2Id,
                    DoesntUntapEffect.targetWhileSourceOnBattlefield(), lockedPerm.getId(), Duration.WHILE_SOURCE_REMAINS);

            sut.untapPermanents(gd, player1Id);

            assertThat(lockedPerm.isTapped()).isTrue();
            assertThat(gd.hasFloatingEffectOnPermanent(lockedPerm.getId(), DoesntUntapEffect.class)).isTrue();
        }

        @Test
        @DisplayName("Permanent with self-scoped DoesntUntapEffect still clears summoning sickness")
        void clearsSummoningSicknessEvenWhenDoesntUntap() {
            Card card = createCardWithName("Colossus of Sardia");
            card.addStaticEffect(DoesntUntapEffect.self());
            Permanent perm = addPermanent(player1Id, card);
            perm.tap();
            perm.setSummoningSick(true);

            sut.untapPermanents(gd, player1Id);

            assertThat(perm.isSummoningSick()).isFalse();
        }
    }

    @Nested
    @DisplayName("May not untap effects")
    class MayNotUntap {

        @Test
        @DisplayName("Tapped permanent with MayNotUntapDuringUntapStepEffect queues a PendingMayAbility")
        void queuesPendingMayAbility() {
            Card card = createCardWithName("Verity Circle Target");
            card.addStaticEffect(new MayNotUntapDuringUntapStepEffect());
            Permanent perm = addPermanent(player1Id, card);
            perm.tap();
            when(gameQueryService.hasActiveStaticEffect(gd, perm, MayNotUntapDuringUntapStepEffect.class))
                    .thenReturn(true);

            sut.untapPermanents(gd, player1Id);

            // Permanent stays tapped — choice is deferred
            assertThat(perm.isTapped()).isTrue();
            // A PendingMayAbility was queued for the controller
            assertThat(gd.pendingMayAbilities).hasSize(1);
            assertThat(gd.pendingMayAbilities.getFirst().controllerId()).isEqualTo(player1Id);
            assertThat(gd.pendingMayAbilities.getFirst().description().renderPublic()).contains("Untap");
        }
    }

    @Nested
    @DisplayName("Seedborn Muse untap")
    class SeedbornMuseUntap {

        @Test
        @DisplayName("Self-scoped effect untaps only its source during an opponent's untap step")
        void selfScopedEffectOnlyUntapsSource() {
            Card waterskinCard = createCardWithName("Bender's Waterskin");
            waterskinCard.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(
                            TurnStep.UNTAP, Subjects.source()));
            Permanent waterskin = addPermanent(player2Id, waterskinCard);
            waterskin.tap();
            Permanent otherPermanent = addPermanent(player2Id, createCardWithName("Other Permanent"));
            otherPermanent.tap();

            sut.untapPermanents(gd, player1Id);

            assertThat(waterskin.isTapped()).isFalse();
            assertThat(otherPermanent.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Non-active player's permanents untap when they control Seedborn Muse")
        void untapsNonActivePlayerWithSeedbornMuse() {
            // Player 2 controls Seedborn Muse
            Card museCard = createCardWithName("Seedborn Muse");
            museCard.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(TurnStep.UNTAP));
            addPermanent(player2Id, museCard);

            // Player 2 also has a tapped creature
            Permanent tappedPerm = addPermanent(player2Id, createCardWithName("Grizzly Bears"));
            tappedPerm.tap();

            sut.untapPermanents(gd, player1Id);

            assertThat(tappedPerm.isTapped()).isFalse();
            verify(gameLogService).append(gd, GameLog.text("Player2 untaps their permanents due to Seedborn Muse."));
        }

        @Test
        @DisplayName("Filtered untap effect only untaps matching permanents")
        void filteredEffectOnlyUntapsMatchingPermanents() {
            // Player 2 controls a permanent with a filtered untap effect
            // A real filter: a set of every permanent you control is the unfiltered (Seedborn Muse) form.
            PermanentPredicate filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate();
            Card effectCard = createCardWithName("Filtered Untapper");
            effectCard.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(TurnStep.UNTAP, filter));
            addPermanent(player2Id, effectCard);

            // Player 2 has two tapped creatures — only one matches the filter
            Permanent matchingPerm = addPermanent(player2Id, createCardWithName("Matching Creature"));
            matchingPerm.tap();
            Permanent nonMatchingPerm = addPermanent(player2Id, createCardWithName("Non-Matching Creature"));
            nonMatchingPerm.tap();

            // Default: permanents don't match the filter
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), eq(filter),
                    any(FilterContext.class))).thenReturn(false);
            // Only the matching permanent passes the filter
            when(predicateEvaluationService.matchesPermanentPredicate(eq(matchingPerm), eq(filter),
                    any(FilterContext.class))).thenReturn(true);

            sut.untapPermanents(gd, player1Id);

            assertThat(matchingPerm.isTapped()).isFalse();
            assertThat(nonMatchingPerm.isTapped()).isTrue();
            verify(gameLogService).append(gd, GameLog.text("Player2 untaps some permanents during opponent's untap step."));
        }

        @Test
        @DisplayName("Source-relative filter only untaps the effect's source")
        void sourceRelativeFilterOnlyUntapsSource() {
            PermanentPredicate filter = new PermanentIsSourcePermanentPredicate();
            Card effectCard = createCardWithName("Source Untapper");
            effectCard.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(TurnStep.UNTAP, filter));
            Permanent source = addPermanent(player2Id, effectCard);
            source.tap();

            Permanent otherPermanent = addPermanent(player2Id, createCardWithName("Other Permanent"));
            otherPermanent.tap();

            when(predicateEvaluationService.matchesPermanentPredicate(eq(source), eq(filter), any()))
                    .thenReturn(true);

            sut.untapPermanents(gd, player1Id);

            assertThat(source.isTapped()).isFalse();
            assertThat(otherPermanent.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Active player's Seedborn Muse does not untap opponent's permanents during own untap step")
        void activePlayerSeedbornMuseDoesNotUntapOpponent() {
            // Player 1 (active) controls Seedborn Muse
            Card museCard = createCardWithName("Seedborn Muse");
            museCard.addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(TurnStep.UNTAP));
            addPermanent(player1Id, museCard);

            // Player 2 has a tapped creature
            Permanent tappedPerm = addPermanent(player2Id, createCardWithName("Grizzly Bears"));
            tappedPerm.tap();

            sut.untapPermanents(gd, player1Id);

            // Player 2's perm stays tapped — player 1's Seedborn Muse only fires
            // during OTHER players' untap steps, not player 1's own
            assertThat(tappedPerm.isTapped()).isTrue();
        }
    }

    @Nested
    @DisplayName("Storage Matrix restriction")
    class StorageMatrixRestriction {

        @Test
        @DisplayName("Applies when an untapped Storage Matrix is out and the active player has a tapped permanent")
        void appliesWithUntappedMatrixAndTappedPermanent() {
            Card matrixCard = createCardWithName("Storage Matrix");
            matrixCard.addStaticEffect(new StorageMatrixEffect());
            Permanent matrix = addPermanent(player1Id, matrixCard);
            when(gameQueryService.hasActiveStaticEffect(gd, matrix, StorageMatrixEffect.class)).thenReturn(true);
            addPermanent(player1Id, createCardWithName("Grizzly Bears")).tap();

            assertThat(sut.storageMatrixRestrictionApplies(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Does not apply when the Storage Matrix is tapped")
        void doesNotApplyWhenMatrixTapped() {
            Card matrixCard = createCardWithName("Storage Matrix");
            matrixCard.addStaticEffect(new StorageMatrixEffect());
            addPermanent(player1Id, matrixCard).tap();
            addPermanent(player1Id, createCardWithName("Grizzly Bears")).tap();

            assertThat(sut.storageMatrixRestrictionApplies(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Does not apply when the active player has nothing tapped")
        void doesNotApplyWithNothingTapped() {
            Card matrixCard = createCardWithName("Storage Matrix");
            matrixCard.addStaticEffect(new StorageMatrixEffect());
            addPermanent(player1Id, matrixCard);

            assertThat(sut.storageMatrixRestrictionApplies(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Restricted untap only untaps permanents matching the chosen-type predicate")
        void restrictedUntapOnlyUntapsMatching() {
            PermanentPredicate chosenType = new PermanentTruePredicate();
            Permanent matching = addPermanent(player1Id, createCardWithName("Matching"));
            matching.tap();
            Permanent nonMatching = addPermanent(player1Id, createCardWithName("Non-Matching"));
            nonMatching.tap();

            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(), eq(chosenType))).thenReturn(false);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, matching, chosenType)).thenReturn(true);

            sut.untapPermanents(gd, player1Id, chosenType);

            assertThat(matching.isTapped()).isFalse();
            assertThat(nonMatching.isTapped()).isTrue();
        }
    }
}
