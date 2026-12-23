package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingForcedSacrifice;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.BasicLandSearchQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseCreatureForEachPlayerThenSacrificeNonsharingCreaturesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseLandOfEachBasicTypeThenDestroyEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachOpponentSacrificesArtifactAndNonartifactCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerSacrificesOneOfEachTypeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TargetPlayerSacrificesCreatureAndPlaneswalkerEffectHandler;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("SacrificeOrDestroyChosenContinuation")
class SacrificeOrDestroyChosenContinuationTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;
    private PermanentRemovalService permanentRemovalService;
    private DestructionSupport destructionSupport;
    private BasicLandSearchQueueSupport basicLandSearchQueueSupport;
    private BattlefieldEntryService battlefieldEntryService;
    private PreEntryChoiceSupport preEntryChoiceSupport;
    private ResolutionCostPaymentService resolutionCostPaymentService;
    private EachPlayerSacrificesOneOfEachTypeEffectHandler eachPlayerSacrificesOneOfEachTypeHandler;
    private PermanentChoiceHandlerService permanentChoiceHandlerService;
    private SacrificeOrDestroyChosenContinuation continuation;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.add(alice.getId());
        gameData.playerIds.add(bob.getId());
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
        permanentRemovalService = mock(PermanentRemovalService.class);
        destructionSupport = mock(DestructionSupport.class);
        basicLandSearchQueueSupport = mock(BasicLandSearchQueueSupport.class);
        battlefieldEntryService = mock(BattlefieldEntryService.class);
        preEntryChoiceSupport = mock(PreEntryChoiceSupport.class);
        resolutionCostPaymentService = mock(ResolutionCostPaymentService.class);
        eachPlayerSacrificesOneOfEachTypeHandler = mock(EachPlayerSacrificesOneOfEachTypeEffectHandler.class);
        permanentChoiceHandlerService = mock(PermanentChoiceHandlerService.class);
        ObjectProvider<PermanentChoiceHandlerService> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(permanentChoiceHandlerService);
        continuation = new SacrificeOrDestroyChosenContinuation(gameQueryService, mock(GameLogService.class),
                permanentRemovalService, mock(PredicateEvaluationService.class), destructionSupport,
                basicLandSearchQueueSupport, battlefieldEntryService, preEntryChoiceSupport,
                resolutionCostPaymentService,
                mock(ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffectHandler.class),
                mock(TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffectHandler.class),
                mock(TargetPlayerSacrificesCreatureAndPlaneswalkerEffectHandler.class),
                mock(EachOpponentSacrificesArtifactAndNonartifactCreatureEffectHandler.class),
                eachPlayerSacrificesOneOfEachTypeHandler,
                mock(ChooseCreatureForEachPlayerThenSacrificeNonsharingCreaturesEffectHandler.class),
                mock(ChooseLandOfEachBasicTypeThenDestroyEffectHandler.class),
                provider);
    }

    private Permanent permanent(String name) {
        Card card = new Card();
        card.setName(name);
        Permanent permanent = new Permanent(card);
        when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
        return permanent;
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    private static MultiPermanentChoiceContext.ResolutionCostPayment ransom(
            com.github.laxika.magicalvibes.model.effect.CostEffect cost) {
        return new MultiPermanentChoiceContext.ResolutionCostPayment(cost, UUID.randomUUID(), new Card(), null, 1);
    }

    @Nested
    @DisplayName("Which answers are asked about death replacements first")
    class KillsFirst {

        @Test
        @DisplayName("A forced sacrifice kills before it changes anything")
        void forcedSacrificeKillsFirst() {
            assertThat(continuation.killsBeforeChangingAnything(new MultiPermanentChoiceContext.ForcedSacrifice(
                    alice.getId(), List.of(), List.of()), List.of())).isTrue();
        }

        @Test
        @DisplayName("A sacrifice ransom kills first, a waterbend ransom kills nothing")
        void onlySacrificeRansomKillsFirst() {
            assertThat(continuation.killsBeforeChangingAnything(ransom(new SacrificePermanentCost(
                    new PermanentIsCreaturePredicate(), "a creature")), List.of())).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(ransom(new WaterbendCost(2)), List.of()))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("How many permanents an answer picks")
    class Counts {

        @Test
        @DisplayName("A forced sacrifice picks exactly as many as the prompt asks")
        void forcedSacrificeExactlyMax() {
            assertThat(new MultiPermanentChoiceContext.ForcedSacrifice(alice.getId(), List.of(), List.of())
                    .selectionCount(2)).isEqualTo(SelectionCount.exactly(2));
        }

        @Test
        @DisplayName("A sacrifice to enter picks exactly the required number or none")
        void sacrificeToEnterExactlyOrNone() {
            assertThat(new MultiPermanentChoiceContext.SacrificePermanentsToEnter(alice.getId(), null, 2)
                    .selectionCount(5)).isEqualTo(SelectionCount.exactlyOrNone(2));
        }

        @Test
        @DisplayName("Keeping the chosen while the rest are destroyed picks any number when no count is required")
        void destroyRestUpToWithoutRequiredCount() {
            var context = new MultiPermanentChoiceContext.DestroyRestChoice(List.of(), List.of(), "Wrath", null,
                    "", false, 0);
            assertThat(context.selectionCount(3)).isEqualTo(SelectionCount.upTo(3));
        }

        @Test
        @DisplayName("The AI is offered only the exact number a forced sacrifice takes")
        void forcedSacrificeLegalOptionsExact() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), 2,
                    new MultiPermanentChoiceContext.ForcedSacrifice(alice.getId(), List.of(), List.of()), "");
            var options = (com.github.laxika.magicalvibes.model.InteractionOptions.MultiPermanentPick)
                    choice.legalOptions();
            assertThat(options.minCount()).isEqualTo(2);
            assertThat(options.maxCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("Accepting \"sacrifice this, destroy target creature\" needs a target")
        void sacrificeSelfToDestroyNeedsTarget() {
            assertThat(new MultiPermanentChoiceContext.SacrificeSelfToDestroy(UUID.randomUUID(), false)
                    .selectionCount(1).allows(0)).isFalse();
        }
    }

    @Nested
    @DisplayName("Answers the game state makes illegal")
    class Validate {

        @Test
        @DisplayName("A creature and a planeswalker must both be chosen")
        void creatureAndPlaneswalkerBothRequired() {
            UUID creature = UUID.randomUUID();
            UUID otherCreature = UUID.randomUUID();
            var context = new MultiPermanentChoiceContext.TargetPlayerSacrificesCreatureAndPlaneswalker(
                    bob.getId(), List.of(creature, otherCreature), List.of(UUID.randomUUID()), 2, "Source");

            assertThatThrownBy(() -> continuation.validate(gameData, bob, context, List.of(creature, otherCreature)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("The selection must include a creature and a planeswalker");
        }

        @Test
        @DisplayName("An attack cost can't be paid with a permanent the attacker no longer controls")
        void attackCostPermanentOfAnotherPlayerRefused() {
            Permanent stolen = permanent("Bear");
            when(gameQueryService.findPermanentController(gameData, stolen.getId())).thenReturn(bob.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.SacrificeAttackCost(1), List.of(stolen.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("A selected permanent is no longer controlled by the attacker");
        }

        @Test
        @DisplayName("A permanent to sacrifice to enter that is gone is refused")
        void goneSacrificeToEnterRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.SacrificePermanentsToEnter(alice.getId(), null, 1),
                    List.of(UUID.randomUUID())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("A selected permanent no longer exists");
        }

        @Test
        @DisplayName("A ransom answer is checked by the cost payment service")
        void ransomValidatedByService() {
            var context = ransom(new WaterbendCost(2));
            List<UUID> ids = List.of(UUID.randomUUID());

            continuation.validate(gameData, alice, context, ids);

            verify(resolutionCostPaymentService).validateMultiPermanentChoice(gameData, alice.getId(), ids, context);
        }
    }

    @Nested
    @DisplayName("Applying an answer")
    class Apply {

        @Test
        @DisplayName("A sacrifice ransom ends keeping priority passes, a waterbend ransom without")
        void ransomEndings() {
            var sacrifice = ransom(new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature"));
            var waterbend = ransom(new WaterbendCost(2));

            assertThat(continuation.apply(gameData, alice, sacrifice, List.of()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            assertThat(continuation.apply(gameData, alice, waterbend, List.of()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(resolutionCostPaymentService).completeMultiPermanentChoice(gameData, alice.getId(), List.of(),
                    sacrifice);
            verify(resolutionCostPaymentService).completeMultiPermanentChoice(gameData, alice.getId(), List.of(),
                    waterbend);
        }

        @Test
        @DisplayName("An each-player sacrifice with choosers left asks the next one and sacrifices nothing yet")
        void forcedSacrificeAsksNextChooser() {
            UUID chosen = UUID.randomUUID();
            UUID earlier = UUID.randomUUID();
            var next = new PendingForcedSacrifice(bob.getId(), 1, List.of(UUID.randomUUID()));
            var context = new MultiPermanentChoiceContext.ForcedSacrifice(alice.getId(), List.of(next),
                    List.of(earlier));

            Epilogue ending = continuation.apply(gameData, alice, context, List.of(chosen));

            verify(destructionSupport).beginNextForcedSacrificeFromQueue(gameData, List.of(next),
                    List.of(earlier, chosen), true, null, false, false);
            verify(destructionSupport, never()).performSimultaneousSacrifice(any(), anyList());
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A direct forced sacrifice sacrifices at once and ends keeping priority passes")
        void directForcedSacrifice() {
            UUID chosen = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ForcedSacrifice(alice.getId(), List.of(), List.of()),
                    List.of(chosen));

            verify(destructionSupport).performSimultaneousSacrifice(gameData, List.of(chosen));
            verify(permanentRemovalService).removeOrphanedAuras(gameData);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A one-of-each-type sacrifice that asks the next pick ends there; the last pick ends with SBA")
        void oneOfEachTypeEndings() {
            var context = new MultiPermanentChoiceContext.EachPlayerSacrificeOneOfEachTypeChoice(
                    List.of(alice.getId()), 0, 0, List.of(), List.of(), "Release");
            awaitSomething();

            assertThat(continuation.apply(gameData, alice, context, List.of())).isEqualTo(Epilogue.NONE);
            verify(permanentRemovalService, never()).removeOrphanedAuras(gameData);

            gameData.interaction.clearAwaitingInput();
            assertThat(continuation.apply(gameData, alice, context, List.of()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(permanentRemovalService).removeOrphanedAuras(gameData);
        }

        @Test
        @DisplayName("Declining a sacrifice to enter lets it go on entering without the rerun flag")
        void declinedSacrificeToEnter() {
            var entering = new com.github.laxika.magicalvibes.model.BattlefieldEntryRequest(alice.getId(),
                    new Permanent(new Card()), java.util.Set.of(), List.of(), 0, false, List.of());
            gameData.deathReplacementsCanRerunEffect = true;

            Epilogue ending = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.SacrificePermanentsToEnter(alice.getId(), entering, 2),
                    List.of());

            assertThat(gameData.deathReplacementsCanRerunEffect).isFalse();
            verify(destructionSupport, never()).sacrificeTogether(any(), anyList(), any());
            verify(battlefieldEntryService).completeEntryCost(gameData, entering, false);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A devour sacrifice hands the entry back to the pre-entry support, which ends it")
        void devourEndsThroughEntry() {
            var context = new MultiPermanentChoiceContext.DevourSacrifice(null, alice.getId(), null);
            List<UUID> ids = List.of(UUID.randomUUID());

            assertThat(continuation.apply(gameData, alice, context, ids)).isEqualTo(Epilogue.NONE);
            verify(preEntryChoiceSupport).completeDevour(gameData, ids, context);
        }

        @Test
        @DisplayName("A destroy after sacrificing the source that stops to ask is stored to be applied again alone")
        void sacrificeSelfThenDestroyStopsAtDestroy() {
            Permanent source = permanent("Source");
            Permanent target = permanent("Target");
            when(gameQueryService.findPermanentController(gameData, source.getId())).thenReturn(alice.getId());
            DepartureResult sacrificed = mock(DepartureResult.class);
            when(sacrificed.sacrificed()).thenReturn(true);
            when(destructionSupport.sacrificeAndLog(gameData, source, alice.getId())).thenReturn(sacrificed);
            when(permanentChoiceHandlerService.runAskingDeathReplacementsFirst(eq(gameData), any(), any()))
                    .thenReturn(true);

            Epilogue ending = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.SacrificeSelfToDestroy(source.getId(), true),
                    List.of(target.getId()));

            ArgumentCaptor<GameData.DeathReplacementChoiceReplay> replay =
                    ArgumentCaptor.forClass(GameData.DeathReplacementChoiceReplay.class);
            verify(permanentChoiceHandlerService).runAskingDeathReplacementsFirst(eq(gameData), any(),
                    replay.capture());
            var stored = (GameData.ContinuationReplay) replay.getValue();
            var carrier = (PendingInteraction.MultiPermanentChoice) stored.carrier();
            assertThat(stored.player()).isSameAs(alice);
            assertThat(stored.answer()).isEqualTo(List.of(target.getId()));
            assertThat(carrier.context()).isEqualTo(
                    new MultiPermanentChoiceContext.SacrificeSelfToDestroy(source.getId(), true, true));
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("An attack's sacrifice cost sacrifices the chosen together and ends keeping priority passes")
        void attackCostSacrifice() {
            Permanent chosen = permanent("Bear");

            Epilogue ending = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.SacrificeAttackCost(1),
                    List.of(chosen.getId()));

            verify(destructionSupport).sacrificeTogether(gameData, List.of(chosen), alice.getId());
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }
}
