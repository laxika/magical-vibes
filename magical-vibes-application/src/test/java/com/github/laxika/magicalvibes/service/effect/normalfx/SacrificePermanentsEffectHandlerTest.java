package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestDepartures;
import com.github.laxika.magicalvibes.model.StepKind;
import static com.github.laxika.magicalvibes.testutil.AskedChoices.lastPermanentChoiceContext;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit coverage for the collapsed {@link SacrificePermanentsEffectHandler}. Consolidates the former
 * {@code SacrificeCreatureEffectHandlerTest} and {@code EachOpponentSacrificesCreatureEffectHandlerTest}
 * (the creature single-select mechanic) and adds coverage for the multi-permanent mechanic, nested by
 * recipient. Behavioural end-to-end coverage lives in the card tests (Cruel Edict, Geth's Verdict,
 * Grave Pact, Storm Fleet Arsonist, Yawning Fissure, Destructive Force, The Eldest Reborn).
 */
@ExtendWith(MockitoExtension.class)
class SacrificePermanentsEffectHandlerTest {

    @Test
    @DisplayName("A player's automatic sacrifices leave together and share one last-known snapshot")
    void singlePlayerAutomaticSacrificesShareTheSimultaneousDeathSnapshot() {
        Permanent first = addPermanent(player1Id, "First land", CardType.LAND);
        Permanent second = addPermanent(player1Id, "Second land", CardType.LAND);
        stubCount(2);
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);
        for (Permanent permanent : List.of(first, second)) {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            org.mockito.Mockito.doAnswer(invocation -> {
                assertThat(gd.leavingTogether)
                        .containsKeys(first.getId(), second.getId());
                return Zone.GRAVEYARD;
            }).when(permanentRemovalService).depart(eq(gd), eq(permanent), any(), any());
        }

        handler.resolve(gd, entry(player1Id, null),
                new SacrificePermanentsEffect(2, new PermanentTruePredicate(), Subjects.you())
                        .withSimultaneousChoices());

        verify(permanentRemovalService).depart(eq(gd), eq(first), eq(DepartureIntent.sacrifice(first.getId())), any());
        verify(permanentRemovalService).depart(eq(gd), eq(second), eq(DepartureIntent.sacrifice(second.getId())), any());
        assertThat(gd.leavingTogether).isEmpty();
    }

    @Test
    @DisplayName("Simultaneous sacrifice choices start with the active player even with a single legal creature")
    void simultaneousChoicesStartWithTheActivePlayerEvenForASingleLegalCreature() {
        gd.activePlayerId = player2Id;
        Permanent first = addPermanent(player1Id, "First creature", CardType.CREATURE);
        addPermanent(player1Id, "Another creature", CardType.CREATURE);
        Permanent second = addPermanent(player2Id, "Second creature", CardType.CREATURE);
        stubCount(1);
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

        handler.resolve(gd, entry(player1Id, null),
                creatureSac(Subjects.eachPlayer()).withSimultaneousChoices());

        verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(player2Id),
                eq(List.of(second.getId())), eq(1),
                argThat(context -> context instanceof MultiPermanentChoiceContext.ForcedSacrifice sacrifice
                        && sacrifice.accumulatedSacrificeIds().isEmpty()), anyString());
        verifyNoInteractions(permanentRemovalService);
        assertThat(gd.playerBattlefields.get(player1Id)).contains(first);
    }

    @Test
    @DisplayName("Without handed target cards, the filter reads the entry's target permanent as the target card")
    void filterReadsTheEntrysTargetPermanentAsTheTargetCard() {
        Permanent target = addPermanent(player1Id, "Targeted creature", CardType.CREATURE);
        addPermanent(player1Id, "Other creature", CardType.CREATURE);
        stubCount(1);
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

        handler.resolve(gd, entry(player1Id, target.getId()),
                new SacrificePermanentsEffect(1, new PermanentIsLandPredicate(), Subjects.you()));

        verify(predicateEvaluationService, org.mockito.Mockito.atLeastOnce()).matchesPermanentPredicate(
                any(Permanent.class), any(PermanentPredicate.class),
                argThat(context -> target.getOriginalCard().getId().equals(context.targetCardId())));
    }

    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private GraveyardService graveyardService;
    @Mock private DamagePreventionService damagePreventionService;
    @Mock private GameOutcomeService gameOutcomeService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private LifeSupport lifeSupport;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @InjectMocks private DestructionSupport destructionSupport;

    private SacrificePermanentsEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        handler = new SacrificePermanentsEffectHandler(destructionSupport, gameLogService,
                gameQueryService, predicateEvaluationService, playerInputService, amountEvaluationService,
                new SubjectResolutionService(gameQueryService, predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)));
        lenient().when(gameQueryService.canEffectCauseSacrifice(any(), any(), any())).thenReturn(true);
        lenient().when(permanentRemovalService.canDepart(any(), any(), any())).thenReturn(true);
        lenient().when(permanentRemovalService.depart(any(), any(), any(), any())).thenReturn(Zone.GRAVEYARD);
        lenient().when(gameQueryService.triggeredAbilityCanMoveCreatureToken(any(), any())).thenReturn(true);
        lenient().when(gameQueryService.findPermanentById(any(), any())).thenAnswer(invocation -> {
            UUID permanentId = invocation.getArgument(1);
            return gd.playerBattlefields.values().stream().flatMap(List::stream)
                    .filter(permanent -> permanent.getId().equals(permanentId)).findFirst().orElse(null);
        });
        TestDepartures.withoutReplacements(permanentRemovalService);
        org.springframework.test.util.ReflectionTestUtils.setField(destructionSupport, "departureService",
                new DepartureService(gameQueryService, permanentRemovalService, graveyardService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport.class), gameLogService));
    }


    private Card createCard(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private Permanent addPermanent(UUID playerId, String name, CardType type) {
        Permanent permanent = new Permanent(createCard(name, type));
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    private StackEntry entry(UUID controllerId, UUID targetId) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Source", CardType.SORCERY),
                controllerId, "Source", List.of(), 0, targetId, null);
    }

    private SacrificePermanentsEffect creatureSac(PlayerSubject player) {
        return new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), player);
    }

    private void stubCount(int count) {
        lenient().when(amountEvaluationService.evaluate(any(GameData.class), any(DynamicAmount.class),
                any(AmountContext.class))).thenReturn(count);
    }

    @Nested
    @DisplayName("Target player sacrifices a creature they choose")
    class TargetPlayerCreature {

        @Test
        @DisplayName("Opponent with one creature sacrifices it automatically")
        void autoSacrificesOnlyCreature() {
            Permanent bears = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);

            when(gameQueryService.isCreature(gd, bears)).thenReturn(true);
            when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);

            handler.resolve(gd, entry(player1Id, player2Id), creatureSac(Subjects.targetPlayer()));

            verify(permanentRemovalService).depart(eq(gd), eq(bears), eq(DepartureIntent.sacrifice(bears.getId())), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player2 sacrifices Grizzly Bears.")));
        }

        @Test
        @DisplayName("Opponent with multiple creatures is prompted with SacrificeCreature single-select")
        void promptsChoiceWithMultipleCreatures() {
            Permanent bears = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
            Permanent spider = addPermanent(player2Id, "Giant Spider", CardType.CREATURE);

            when(gameQueryService.isCreature(gd, bears)).thenReturn(true);
            when(gameQueryService.isCreature(gd, spider)).thenReturn(true);

            handler.resolve(gd, entry(player1Id, player2Id), creatureSac(Subjects.targetPlayer()));

            assertThat(lastPermanentChoiceContext(playerInputService))
                    .isInstanceOf(PermanentChoiceContext.SacrificeCreature.class);
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(player2Id), any(), any(), anyString());
        }

        @Test
        @DisplayName("No effect when opponent has no creatures")
        void noEffectWithNoCreatures() {
            handler.resolve(gd, entry(player1Id, player2Id), creatureSac(Subjects.targetPlayer()));

            verify(gameLogService).append(gd, GameLog.text("Player2 has no creatures to sacrifice."));
            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }

        @Test
        @DisplayName("No effect when there is no valid target player")
        void noEffectWithoutTargetPlayer() {
            handler.resolve(gd, entry(player1Id, null), creatureSac(Subjects.targetPlayer()));

            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
            verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
        }

        @Test
        @DisplayName("A player an opponent's effect can't make sacrifice is skipped entirely")
        void protectedPlayerDoesNotSacrifice() {
            addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);

            when(gameQueryService.canEffectCauseSacrifice(gd, player2Id, player1Id)).thenReturn(false);

            handler.resolve(gd, entry(player1Id, player2Id), creatureSac(Subjects.targetPlayer()));

            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
            verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
        }
    }

    @Nested
    @DisplayName("The controller sacrifices any number of matching permanents")
    class AnyNumber {

        private SacrificePermanentsEffect anyNumberOfLands() {
            return SacrificePermanentsEffect.anyNumber(new PermanentIsLandPredicate(), Subjects.you());
        }

        @Test
        @DisplayName("A lone matching permanent is offered, not sacrificed automatically, with none allowed")
        void loneMatchIsStillAsked() {
            Permanent forest = addPermanent(player1Id, "Forest", CardType.LAND);
            stubCount(Integer.MAX_VALUE);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(forest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, null), anyNumberOfLands());

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(player1Id), eq(List.of(forest.getId())),
                    eq(1), any(MultiPermanentChoiceContext.SacrificeAnyNumberAndRecordCount.class), anyString());
            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Offers every matching permanent up to all of them")
        void offersEveryMatch() {
            Permanent forest = addPermanent(player1Id, "Forest", CardType.LAND);
            Permanent island = addPermanent(player1Id, "Island", CardType.LAND);
            stubCount(Integer.MAX_VALUE);
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, null), anyNumberOfLands());

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(player1Id),
                    eq(List.of(forest.getId(), island.getId())), eq(2),
                    any(MultiPermanentChoiceContext.SacrificeAnyNumberAndRecordCount.class), anyString());
        }

        @Test
        @DisplayName("With no matching permanent there is no prompt and the step records nothing sacrificed")
        void noMatchNoPrompt() {
            addPermanent(player1Id, "Grizzly Bears", CardType.CREATURE);
            stubCount(Integer.MAX_VALUE);
            StackEntry resolvingEntry = entry(player1Id, null);

            handler.resolve(gd, resolvingEntry, anyNumberOfLands());

            verify(playerInputService, never()).beginMultiPermanentChoice(any(), any(), any(), anyInt(), any(), anyString());
            assertThat(resolvingEntry.getResolutionResults().outcome(StepKind.SACRIFICE).happened()).isFalse();
        }

        @Test
        @DisplayName("Is one player's choice: an each-player subject is refused")
        void refusesEachPlayer() {
            assertThatThrownBy(() -> SacrificePermanentsEffect.anyNumber(new PermanentIsLandPredicate(),
                    Subjects.eachPlayer())).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Target player sacrifices matching permanents")
    class TargetPlayerPermanents {

        private SacrificePermanentsEffect landSac() {
            return new SacrificePermanentsEffect(1, new PermanentIsLandPredicate(),
                    Subjects.targetPlayer());
        }

        @Test
        @DisplayName("Sacrifices the only matching permanent automatically")
        void autoSacrificesOnlyMatch() {
            Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(forest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, player2Id), landSac());

            verify(permanentRemovalService).depart(eq(gd), eq(forest), eq(DepartureIntent.sacrifice(forest.getId())), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player2 sacrifices Forest.")));
        }

        @Test
        @DisplayName("Records the number of automatically sacrificed permanents when requested")
        void recordsSacrificedCount() {
            Permanent firstForest = addPermanent(player1Id, "Forest", CardType.LAND);
            Permanent secondForest = addPermanent(player1Id, "Forest", CardType.LAND);
            stubCount(2);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(firstForest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(secondForest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);
            StackEntry resolvingEntry = entry(player1Id, null);

            handler.resolve(gd, resolvingEntry, new SacrificePermanentsEffect(
                    2, new PermanentIsLandPredicate(), Subjects.you())
                    .withRecordedSacrificeCount());

            assertThat(resolvingEntry.getEventValue()).isEqualTo(2);
            verify(permanentRemovalService).depart(eq(gd), eq(firstForest), eq(DepartureIntent.sacrifice(firstForest.getId())), any());
            verify(permanentRemovalService).depart(eq(gd), eq(secondForest), eq(DepartureIntent.sacrifice(secondForest.getId())), any());
        }

        @Test
        @DisplayName("Records the matching permanent's power before sacrificing it")
        void recordsSacrificedPower() {
            Permanent bears = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
            Permanent giant = addPermanent(player2Id, "Hill Giant", CardType.CREATURE);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(bears),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(false);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(giant),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);
            when(gameQueryService.getEffectivePower(gd, giant)).thenReturn(3);
            StackEntry resolvingEntry = entry(player1Id, player2Id);

            handler.resolve(gd, resolvingEntry, new SacrificePermanentsEffect(
                    1, new PermanentTruePredicate(), Subjects.targetPlayer())
                    .withRecordedSacrificedPower());

            assertThat(resolvingEntry.getEventValue()).isEqualTo(3);
            verify(permanentRemovalService).depart(eq(gd), eq(giant), eq(DepartureIntent.sacrifice(giant.getId())), any());
        }

        @Test
        @DisplayName("Prompts multi-permanent ForcedSacrifice choice when more matches than count")
        void promptsForcedSacrificeChoice() {
            Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);
            Permanent island = addPermanent(player2Id, "Island", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, player2Id), landSac());

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(player2Id),
                    any(), eq(1), any(MultiPermanentChoiceContext.ForcedSacrifice.class), anyString());
            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Carries recorded-count state through a prompted sacrifice")
        void carriesRecordedCountThroughPromptedSacrifice() {
            addPermanent(player1Id, "Forest", CardType.LAND);
            addPermanent(player1Id, "Island", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, null), new SacrificePermanentsEffect(
                    1, new PermanentIsLandPredicate(), Subjects.you())
                    .withRecordedSacrificeCount());

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(player1Id), any(), eq(1),
                    argThat(context -> context instanceof MultiPermanentChoiceContext.ForcedSacrifice forced
                            && forced.recordSacrificedCount()), anyString());
        }

        @Test
        @DisplayName("Logs when the target player has no permanents at all")
        void logsWhenNoPermanents() {
            stubCount(1);

            handler.resolve(gd, entry(player1Id, player2Id), landSac());

            verify(gameLogService).append(gd, GameLog.text("Player2 has no permanents to sacrifice."));
        }

        @Test
        @DisplayName("Logs when the target player has no matching permanents")
        void logsWhenNoMatch() {
            Permanent bears = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(bears),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(false);

            handler.resolve(gd, entry(player1Id, player2Id), landSac());

            verify(gameLogService).append(gd, GameLog.text("Player2 has no matching permanents to sacrifice."));
            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }

        @Test
        @DisplayName("A dynamic count of zero sacrifices nothing and prompts no choice")
        void zeroCountIsNoOp() {
            Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);
            stubCount(0);
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(eq(forest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, player2Id), landSac());

            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
            verify(playerInputService, never()).beginMultiPermanentChoice(any(), any(), any(),
                    anyInt(), any(), anyString());
        }

        @Test
        @DisplayName("Resolves a controller-directed sacrifice for an explicitly supplied player")
        void resolvesForExplicitPlayer() {
            Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(forest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolveForPlayer(gd, entry(player1Id, null), new SacrificePermanentsEffect(
                    1, new PermanentIsLandPredicate(), Subjects.you()), player2Id);

            verify(permanentRemovalService).depart(eq(gd), eq(forest), eq(DepartureIntent.sacrifice(forest.getId())), any());
        }
    }

    @Nested
    @DisplayName("The controller sacrifices a creature")
    class ControllerCreature {

        @Test
        @DisplayName("Controller with one creature sacrifices it automatically")
        void controllerSacrificesOnlyCreature() {
            Permanent bears = addPermanent(player1Id, "Grizzly Bears", CardType.CREATURE);

            when(gameQueryService.isCreature(gd, bears)).thenReturn(true);
            when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);

            handler.resolve(gd, entry(player1Id, null), creatureSac(Subjects.you()));

            verify(permanentRemovalService).depart(eq(gd), eq(bears), eq(DepartureIntent.sacrifice(bears.getId())), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player1 sacrifices Grizzly Bears.")));
        }
    }

    @Nested
    @DisplayName("Each opponent sacrifices a creature")
    class EachOpponentCreature {

        @Test
        @DisplayName("Each opponent with one creature sacrifices it")
        void opponentSacrificesOnlyCreature() {
            Permanent bears = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);

            when(gameQueryService.isCreature(gd, bears)).thenReturn(true);
            when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);

            handler.resolve(gd, entry(player1Id, null), creatureSac(Subjects.eachOpponent()));

            verify(permanentRemovalService).depart(eq(gd), eq(bears), eq(DepartureIntent.sacrifice(bears.getId())), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player2 sacrifices Grizzly Bears.")));
        }

        @Test
        @DisplayName("No effect when opponent has no creatures; controller is not asked")
        void noEffectWhenOpponentHasNoCreatures() {
            handler.resolve(gd, entry(player1Id, null), creatureSac(Subjects.eachOpponent()));

            verify(gameLogService).append(gd, GameLog.text("Player2 has no creatures to sacrifice."));
            verify(gameLogService, never()).append(gd, GameLog.text("Player1 has no creatures to sacrifice."));
            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Each player sacrifices matching permanents in APNAP order")
    class EachPlayerPermanents {

        private SacrificePermanentsEffect landSac(PlayerSubject player) {
            return new SacrificePermanentsEffect(1, new PermanentIsLandPredicate(), player);
        }

        @Test
        @DisplayName("Each player auto-sacrifices when matches do not exceed the count (simultaneous)")
        void eachPlayerAutoSacrificesSimultaneously() {
            Permanent forest = addPermanent(player1Id, "Forest", CardType.LAND);
            Permanent island = addPermanent(player2Id, "Island", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);
            when(gameQueryService.findPermanentById(gd, forest.getId())).thenReturn(forest);
            when(gameQueryService.findPermanentById(gd, island.getId())).thenReturn(island);

            handler.resolve(gd, entry(player1Id, null), landSac(Subjects.eachPlayer()));

            verify(permanentRemovalService).depart(eq(gd), eq(forest), eq(DepartureIntent.sacrifice(forest.getId())), any());
            verify(permanentRemovalService).depart(eq(gd), eq(island), eq(DepartureIntent.sacrifice(island.getId())), any());
        }

        @Test
        @DisplayName("Queues a forced-sacrifice choice when a player has more matches than the count")
        void queuesChoiceWhenMoreMatchesThanCount() {
            addPermanent(player2Id, "Forest", CardType.LAND);
            addPermanent(player2Id, "Island", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, null), landSac(Subjects.eachPlayer()));

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(player2Id), any(), eq(1),
                    any(MultiPermanentChoiceContext.ForcedSacrifice.class), anyString());
        }
    }

    @Nested
    @DisplayName("The targeted player, or the targeted permanent's controller, sacrifices")
    class TargetPlayerOrPermanentController {

        private SacrificePermanentsEffect anyPermanentSac() {
            return new SacrificePermanentsEffect(1, new PermanentTruePredicate(),
                    Subjects.allOf(Subjects.targetPlayerDeclaredElsewhere(), Subjects.controllerOf(Subjects.target())));
        }

        @Test
        @DisplayName("When targetId is a player, that player sacrifices")
        void targetedPlayerSacrifices() {
            Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(forest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, player2Id), anyPermanentSac());

            verify(permanentRemovalService).depart(eq(gd), eq(forest), eq(DepartureIntent.sacrifice(forest.getId())), any());
            verify(gameLogService).append(gd, GameLog.playerSacrifices("Player2", forest.getCard()));
        }

        @Test
        @DisplayName("When targetId is a planeswalker, its controller sacrifices")
        void targetedPlaneswalkerControllerSacrifices() {
            UUID planeswalkerId = UUID.randomUUID();
            when(gameQueryService.findPermanentController(gd, planeswalkerId)).thenReturn(player2Id);
            Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);
            stubCount(1);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(forest),
                    any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            handler.resolve(gd, entry(player1Id, planeswalkerId), anyPermanentSac());

            verify(permanentRemovalService).depart(eq(gd), eq(forest), eq(DepartureIntent.sacrifice(forest.getId())), any());
            verify(gameLogService).append(gd, GameLog.playerSacrifices("Player2", forest.getCard()));
        }

        @Test
        @DisplayName("No effect when the targeted planeswalker has no controller")
        void noEffectWhenControllerMissing() {
            UUID planeswalkerId = UUID.randomUUID();
            when(gameQueryService.findPermanentController(gd, planeswalkerId)).thenReturn(null);

            handler.resolve(gd, entry(player1Id, planeswalkerId), anyPermanentSac());

            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }
    }
}
