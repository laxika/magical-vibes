package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPileDisposition;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.PermanentAuctionService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.entryfx.UpgradeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.BendOrBreakEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseAttackTargetsForCreatedTokensEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOpponentForTargetingRelayEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOpponentGainsControlOfSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOpponentThenSearchLandDifferenceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenOpponentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DawnbreakReclaimerEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileSelfAndReturnUnderOpponentControlEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.InventoryManagementEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.JuxtaposeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.MemoriesReturningEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapAndChooseOpponentGainsControlOfSourceAndMatchingPermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ToymakersTrapEffectHandler;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceBattlefieldHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Permanent choice continuations: chosen opponents, as-enters choices, spell targets and flow steps")
class OpponentEntryAndFlowChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;
    private PlayerInputService playerInputService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.add(alice.getId());
        gameData.playerIds.add(bob.getId());
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
        playerInputService = mock(PlayerInputService.class);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(bean);
        return provider;
    }

    @Nested
    @DisplayName("An opponent chosen by the controller")
    class ChosenOpponents {

        private ChooseOpponentGainsControlOfSourceEffectHandler gainsControlHandler;
        private ChooseOpponentThenSearchLandDifferenceEffectHandler searchHandler;
        private ToymakersTrapEffectHandler toymakersTrapHandler;
        private DawnbreakReclaimerEffectHandler dawnbreakHandler;
        private ChosenOpponentSupport chosenOpponentSupport;
        private ChosenOpponentChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            gainsControlHandler = mock(ChooseOpponentGainsControlOfSourceEffectHandler.class);
            searchHandler = mock(ChooseOpponentThenSearchLandDifferenceEffectHandler.class);
            toymakersTrapHandler = mock(ToymakersTrapEffectHandler.class);
            dawnbreakHandler = mock(DawnbreakReclaimerEffectHandler.class);
            chosenOpponentSupport = mock(ChosenOpponentSupport.class);
            continuation = new ChosenOpponentChoiceContinuation(gainsControlHandler,
                    mock(ChooseOpponentForTargetingRelayEffectHandler.class), searchHandler,
                    mock(TapAndChooseOpponentGainsControlOfSourceAndMatchingPermanentsEffectHandler.class),
                    mock(ExileSelfAndReturnUnderOpponentControlEffectHandler.class), toymakersTrapHandler,
                    mock(MemoriesReturningEffectHandler.class),
                    mock(ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler.class),
                    mock(BendOrBreakEffectHandler.class), dawnbreakHandler, chosenOpponentSupport,
                    playerInputService);
        }

        @Test
        @DisplayName("An opponent who gains control of the source ends with state-based actions")
        void gainsControlEndsWithSba() {
            var context = new PermanentChoiceContext.ChooseOpponentGainsControlOfSource(UUID.randomUUID(), "Source");

            assertThat(continuation.apply(gameData, alice, context, bob.getId()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(gainsControlHandler).completeChoice(gameData, bob.getId(), context);
        }

        @Test
        @DisplayName("The land-difference search refuses an opponent its handler refuses, before anything changes")
        void searchRefusalComesFromTheHandler() {
            var context = new PermanentChoiceContext.ChooseOpponentThenSearchLandDifference(alice.getId(), null,
                    "Boreas Charger");
            doThrow(new IllegalStateException("Invalid opponent choice"))
                    .when(searchHandler).checkChoice(gameData, bob.getId(), context);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, bob.getId()))
                    .hasMessage("Invalid opponent choice");
        }

        @Test
        @DisplayName("A creature type chooser who is not an opponent is refused")
        void subtypeChooserMustBeAnOpponent() {
            var context = new PermanentChoiceContext.ChooseOpponentForSubtype(alice.getId(), UUID.randomUUID(),
                    List.of(), false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, alice.getId()))
                    .hasMessage("Choose an opponent");
        }

        @Test
        @DisplayName("The chosen opponent is asked the creature type, and nothing more is ended")
        void subtypeChooserIsAsked() {
            UUID permanentId = UUID.randomUUID();
            var context = new PermanentChoiceContext.ChooseOpponentForSubtype(alice.getId(), permanentId,
                    List.of(), true);

            continuation.validate(gameData, alice, context, bob.getId());
            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.NONE);
            verify(playerInputService).beginSubtypeChoice(gameData, bob.getId(), permanentId, List.of(), true);
        }

        @Test
        @DisplayName("Bend or Break's opponent is refused when no pile separation is pending")
        void bendOrBreakNeedsItsState() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.BendOrBreakOpponentChoice(alice.getId()), bob.getId()))
                    .hasMessage("No pending Bend or Break opponent choice");
        }

        @Test
        @DisplayName("A Curator's opponent is refused when no pile separation is pending")
        void curatorNeedsItsState() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.CuratorOpponentChoice(), bob.getId()))
                    .hasMessage("No pending pile separation opponent choice");
        }

        @Test
        @DisplayName("A Curator's opponent separates the piles when the controller chooses the pile")
        void curatorOpponentSeparatesThePiles() {
            List<Card> cards = List.of(card("A"), card("B"));
            gameData.queueInteraction(new PendingPileSeparation(alice.getId(), null, cards, Map.of(), List.of(),
                    List.of(), CardPileDisposition.HAND, true));
            var context = new PermanentChoiceContext.CuratorOpponentChoice();

            continuation.validate(gameData, alice, context, bob.getId());
            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.NONE);

            assertThat(gameData.peekPendingInteraction(PendingPileSeparation.class).targetPlayerId())
                    .isEqualTo(bob.getId());
            verify(playerInputService).beginMultiGraveyardChoice(eq(gameData), eq(bob.getId()), eq(cards), eq(2),
                    any(String.class));
        }

        @Test
        @DisplayName("Toymaker's Trap ends with state-based actions only when its guess was not asked")
        void toymakersTrapEndsUnlessAsking() {
            var context = new PermanentChoiceContext.ToymakersTrapOpponentChoice(alice.getId(), UUID.randomUUID(),
                    card("Toymaker's Trap"), 3);

            assertThat(continuation.apply(gameData, alice, context, bob.getId()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            awaitSomething();
            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Dawnbreak Reclaimer's opponent is recorded and the parked ability resumes")
        void dawnbreakResumes() {
            assertThat(continuation.apply(gameData, alice, new PermanentChoiceContext.DawnbreakReclaimerOpponentChoice(),
                    bob.getId())).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(dawnbreakHandler).completeOpponentChoice(gameData, bob.getId());
        }

        @Test
        @DisplayName("A resolution's \"an opponent\" follow-up goes on with the chosen opponent and ends itself")
        void followUpEndsItself() {
            var context = new PermanentChoiceContext.ChooseOpponentThen(
                    new ChosenOpponentFollowUp.HostileNegotiationsPiles(true));

            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.NONE);
            verify(chosenOpponentSupport).complete(gameData, bob.getId(), context);
        }
    }

    @Nested
    @DisplayName("A choice made as a permanent enters")
    class AsEnters {

        private BattlefieldEntryService battlefieldEntryService;
        private DestructionSupport destructionSupport;
        private PreEntryChoiceSupport preEntryChoiceSupport;
        private AsEntersChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            battlefieldEntryService = mock(BattlefieldEntryService.class);
            destructionSupport = mock(DestructionSupport.class);
            preEntryChoiceSupport = mock(PreEntryChoiceSupport.class);
            continuation = new AsEntersChoiceContinuation(gameQueryService, mock(GameLogService.class),
                    playerInputService, battlefieldEntryService, mock(PermanentChoiceBattlefieldHandlerService.class),
                    mock(UpgradeSupport.class), mock(PermanentCounterSupport.class), mock(EquipSupport.class),
                    mock(DurationClock.class), destructionSupport, mock(PermanentRemovalService.class),
                    provider(mock(AttachmentTriggers.class)), provider(preEntryChoiceSupport));
        }

        @Test
        @DisplayName("What a creature entering attacking attacks is handed to its paused entry, which ends itself")
        void entryAttackTargetResumesTheEntry() {
            var context = new PermanentChoiceContext.EntryAttackTarget(alice.getId(), null);

            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.NONE);
            verify(preEntryChoiceSupport).completeAttackTarget(gameData, bob.getId(), context);
        }

        @Test
        @DisplayName("A chosen creature is refused when the entering permanent is gone")
        void enteringGoneRefused() {
            var context = new PermanentChoiceContext.ChooseCreatureAsEnter(UUID.randomUUID(), alice.getId(),
                    card("Entering"), null, true, 0, false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, UUID.randomUUID()))
                    .hasMessage("Entering permanent no longer exists");
        }

        @Test
        @DisplayName("A chosen creature that is gone is refused")
        void chosenGoneRefused() {
            Permanent entering = new Permanent(card("Entering"));
            when(gameQueryService.findPermanentById(gameData, entering.getId())).thenReturn(entering);
            var context = new PermanentChoiceContext.ChooseCreatureAsEnter(entering.getId(), alice.getId(),
                    entering.getCard(), null, true, 0, false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, UUID.randomUUID()))
                    .hasMessage("Chosen creature no longer exists");
        }

        @Test
        @DisplayName("A land is refused as the chosen nonland permanent, while the controller's own id declines")
        void nonlandChoiceRefusesALand() {
            Permanent entering = new Permanent(card("Entering"));
            Permanent land = new Permanent(card("Forest"));
            when(gameQueryService.findPermanentById(gameData, entering.getId())).thenReturn(entering);
            when(gameQueryService.findPermanentById(gameData, land.getId())).thenReturn(land);
            when(gameQueryService.isLand(gameData, land)).thenReturn(true);
            var context = new PermanentChoiceContext.ChooseNonlandPermanentAsEnter(entering.getId(), alice.getId(),
                    entering.getCard(), null, true, 0, 0, false, List.of(), List.of(), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, land.getId()))
                    .hasMessage("Chosen permanent is not a nonland permanent");
            continuation.validate(gameData, alice, context, alice.getId());
        }

        private BattlefieldEntryRequest entryOf(Card card) {
            return new BattlefieldEntryRequest(alice.getId(), new Permanent(card), java.util.Set.of(), List.of(), 0,
                    false, List.of());
        }

        @Test
        @DisplayName("A sacrifice to enter is refused when the chosen permanent is gone, but may be declined")
        void sacrificeToEnterRefusesAGonePermanent() {
            var context = new PermanentChoiceContext.SacrificePermanentToEnter(alice.getId(),
                    entryOf(card("Trading Post")));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, UUID.randomUUID()))
                    .hasMessage("Target permanent no longer exists");
            continuation.validate(gameData, alice, context, alice.getId());
        }

        @Test
        @DisplayName("Only a sacrifice, not a decline, asks death replacements first")
        void onlyTheSacrificeKills() {
            var toEnter = new PermanentChoiceContext.SacrificePermanentToEnter(alice.getId(),
                    entryOf(card("Trading Post")));
            var casualty = new PermanentChoiceContext.LandCasualty(alice.getId(), entryOf(card("Land")));

            assertThat(continuation.killsBeforeChangingAnything(toEnter, UUID.randomUUID())).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(toEnter, alice.getId())).isFalse();
            assertThat(continuation.killsBeforeChangingAnything(casualty, UUID.randomUUID())).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(casualty, alice.getId())).isFalse();
            assertThat(continuation.killsBeforeChangingAnything(
                    new PermanentChoiceContext.ChooseCreatureAsEnter(UUID.randomUUID(), alice.getId(), card("E"),
                            null, true, 0, false), UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("A declined sacrifice to enter sacrifices nothing and ends with state-based actions")
        void declinedSacrificeToEnter() {
            BattlefieldEntryRequest entering = entryOf(card("Trading Post"));
            var context = new PermanentChoiceContext.SacrificePermanentToEnter(alice.getId(), entering);

            assertThat(continuation.apply(gameData, alice, context, alice.getId()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verifyNoInteractions(destructionSupport);
            verify(battlefieldEntryService).completeEntryCost(gameData, entering, false);
        }

        @Test
        @DisplayName("An Equipment whose chosen creature is gone attaches to nothing and its entry goes on")
        void equipmentWithGoneCreatureStillEnters() {
            Card equipment = card("Equipment");
            var context = new PermanentChoiceContext.ChooseEquipmentToAttachAsEnter(UUID.randomUUID(), alice.getId(),
                    equipment, null, true, 0, 0, false, List.of(), List.of(), List.of());

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(battlefieldEntryService).processCreatureETBEffects(gameData, alice.getId(), equipment, null,
                    true, 0, 0, false, List.of(), List.of(), List.of());
        }
    }

    @Nested
    @DisplayName("A target chosen for a spell on the stack or being cast")
    class SpellTargets {

        private TargetLegalityService targetLegalityService;
        private PsychicBattleSupport psychicBattleSupport;
        private SpellTargetChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            targetLegalityService = mock(TargetLegalityService.class);
            psychicBattleSupport = mock(PsychicBattleSupport.class);
            continuation = new SpellTargetChoiceContinuation(gameQueryService, mock(GameLogService.class),
                    mock(TargetTriggers.class), playerInputService, psychicBattleSupport, targetLegalityService,
                    provider(mock(SpellCastingService.class)));
        }

        private PermanentChoiceContext.OpponentChosenSpellTarget opponentChoice() {
            Card spell = card("Spell");
            return new PermanentChoiceContext.OpponentChosenSpellTarget(spell, new GameData.SpellCastReplay(alice,
                    CastRequest.forCard(spell.getId()).build(), spell.getId(), null, null, null, null, null, false,
                    null), null);
        }

        @Test
        @DisplayName("An opponent with no legal target to choose is refused")
        void opponentWithNoTargetRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice, opponentChoice(), bob.getId()))
                    .hasMessage("No legal creature target remains");
        }

        @Test
        @DisplayName("The chosen opponent is asked the target next, and the state is published")
        void opponentIsAskedNext() {
            UUID creatureId = UUID.randomUUID();
            when(targetLegalityService.computeValidOpponentChosenTargetPermanents(any(), any(), any(), any(),
                    anyInt(), anyBoolean())).thenReturn(List.of(creatureId));
            var context = opponentChoice();

            continuation.validate(gameData, alice, context, bob.getId());
            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.PUBLISH_STATE);
            verify(playerInputService).beginPermanentChoice(eq(gameData), eq(bob.getId()), eq(List.of(creatureId)),
                    any(String.class));
            assertThat(gameData.interaction.permanentChoiceContext())
                    .isEqualTo(new PermanentChoiceContext.OpponentChosenSpellTarget(context.cardToCast(),
                            context.cast(), bob.getId()));
        }

        @Test
        @DisplayName("A retarget of a spell no longer on the stack changes nothing and lets the resolution go on")
        void retargetOfGoneSpell() {
            assertThat(continuation.apply(gameData, alice, new PermanentChoiceContext.SpellRetarget(UUID.randomUUID()),
                    bob.getId())).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A Psychic Battle retarget of a spell no longer on the stack lets the resolution go on")
        void psychicBattleOfGoneSpell() {
            var context = new PermanentChoiceContext.PsychicBattleRetarget(UUID.randomUUID(), alice.getId(),
                    card("Psychic Battle"), 0, List.of());

            assertThat(continuation.apply(gameData, alice, context, bob.getId())).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(psychicBattleSupport, never()).replaceTarget(any(), any(), anyInt(), any());
        }
    }

    @Nested
    @DisplayName("A choice that is one step of a longer flow")
    class FlowSteps {

        private ResolutionCostPaymentService resolutionCostPaymentService;
        private ChoosePermanentsEffectHandler choosePermanentsEffectHandler;
        private ChooseAttackTargetsForCreatedTokensEffectHandler tokenAttackTargetsHandler;
        private FlowStepChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            resolutionCostPaymentService = mock(ResolutionCostPaymentService.class);
            choosePermanentsEffectHandler = mock(ChoosePermanentsEffectHandler.class);
            tokenAttackTargetsHandler = mock(ChooseAttackTargetsForCreatedTokensEffectHandler.class);
            continuation = new FlowStepChoiceContinuation(mock(BattlefieldEntryBatchSupport.class),
                    mock(InventoryManagementEffectHandler.class), mock(PermanentAuctionService.class),
                    mock(ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler.class),
                    choosePermanentsEffectHandler, mock(JuxtaposeSupport.class), tokenAttackTargetsHandler,
                    gameQueryService, provider(resolutionCostPaymentService),
                    provider(mock(com.github.laxika.magicalvibes.service.input.CardChoiceHandlerService.class)));
        }

        @Test
        @DisplayName("A resolution-time cost payment is checked by its service before anything changes")
        void costPaymentChecked() {
            var context = new PermanentChoiceContext.ResolutionCostPayment(new DiscardHandCost(), alice.getId(),
                    card("Source"), bob.getId());
            UUID chosenId = UUID.randomUUID();
            doThrow(new IllegalStateException("That creature can't be blighted"))
                    .when(resolutionCostPaymentService).checkPermanentChoice(gameData, alice.getId(), chosenId,
                            context);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, chosenId))
                    .hasMessage("That creature can't be blighted");
        }

        @Test
        @DisplayName("A cost payment that asks its next pick publishes the state, else ends with state-based actions")
        void costPaymentNextPickOrEnd() {
            var context = new PermanentChoiceContext.ResolutionCostPayment(new DiscardHandCost(), alice.getId(),
                    card("Source"), bob.getId());

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            awaitSomething();
            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.PUBLISH_STATE);
        }

        @Test
        @DisplayName("A recorded permanent whose next chooser is asked publishes the state")
        void recordedPermanentAsksNext() {
            var context = new PermanentChoiceContext.RecordChosenPermanents(null, alice.getId(), List.of(), List.of(),
                    null);
            UUID chosenId = UUID.randomUUID();
            when(choosePermanentsEffectHandler.completeSingleChoice(gameData, chosenId, context)).thenReturn(true);

            assertThat(continuation.apply(gameData, alice, context, chosenId)).isEqualTo(Epilogue.PUBLISH_STATE);
        }

        @Test
        @DisplayName("The first token attacks the chosen target, and the last one's answer ends with state-based actions")
        void tokenAttackTarget() {
            Permanent token = new Permanent(card("Token"));
            when(gameQueryService.findPermanentById(gameData, token.getId())).thenReturn(token);
            var side = new AttackTargetRestriction.Side(bob.getId(), true);
            var context = new PermanentChoiceContext.TokenAttackTargetChoice(alice.getId(), List.of(token.getId()),
                    side);

            assertThat(continuation.apply(gameData, alice, context, bob.getId()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            assertThat(token.getAttackTarget()).isEqualTo(bob.getId());
            verify(tokenAttackTargetsHandler).chooseAttackTargets(gameData, alice.getId(), List.of(), side);
        }

        @Test
        @DisplayName("Juxtapose's tie break ends its own flow")
        void juxtaposeEndsItself() {
            var context = new PermanentChoiceContext.JuxtaposeTieBreak(card("Juxtapose"), alice.getId(), bob.getId(),
                    false, false, null);

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID())).isEqualTo(Epilogue.NONE);
        }
    }
}
