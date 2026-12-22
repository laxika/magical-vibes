package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PlayerSourceNextDamageShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.combat.attack.AttackLegalityService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AttachTargetAuraToAnotherPermanentOfSameTypeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.BalduvianWarlordEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.BlightEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChangeTargetOfTargetSpellToSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseDamageSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePlayerEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CipherSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenAttachedToTargetEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopyOfChosenCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopyOfChosenPermanentYouControlEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopyOfTargetPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSourceChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DemonstrateEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DrawDiscardAndConniveEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachFightsADifferentOneEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExploreEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.GainControlOfDefendingPlayerCreatureAndAttackEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.GrantKeywordToChosenCreatureUntilEndOfTurnEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.MeldWithNamedCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PopulateSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PreventCombatDamageByTargetCreatureIfSharesColorWithChosenPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutCounterOnEitherTargetPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutSacrificedPermanentCountersAndAttachEquipmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RedHerringExchangeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveAllMireCountersFromChosenLandEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveCounterFromChosenOwnPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RevealUntilCardPredicateRestOnBottomRandomEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RingTemptsYouEffectHandler;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SoulbondSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TeachSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TurnOwnCreatureFaceUpEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ZndrsplatsJudgmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.turnup.TurnFaceUpCopyService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Permanent choice continuations: effect completions, resolution steps, chosen permanents, shields, "
        + "resolving entries and face-up copies")
class PermanentChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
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

    private void parkResolution() {
        gameData.pendingEffectResolutionEntry = new StackEntry(card("Spell"), alice.getId());
    }

    @Nested
    @DisplayName("A damage source chosen for a shield")
    class DamageSourceShields {

        private DamageSourceChoiceSupport damageSourceChoiceSupport;
        private DamageSourceShieldContinuation continuation;

        @BeforeEach
        void setUp() {
            damageSourceChoiceSupport = mock(DamageSourceChoiceSupport.class);
            continuation = new DamageSourceShieldContinuation(damageSourceChoiceSupport, gameQueryService,
                    mock(GameLogService.class));
        }

        @Test
        @DisplayName("A source that can no longer be found is refused")
        void goneSourceRefused() {
            var context = new PermanentChoiceContext.PreventNextDamageFromSourceToYouAndYourCreaturesChoice(
                    alice.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Chosen source no longer exists");
        }

        @Test
        @DisplayName("A redirection source that can no longer be found is refused with its own message")
        void goneRedirectSourceRefused() {
            var context = new PermanentChoiceContext.RedirectCreatureDamageSourceChoice(alice.getId(),
                    UUID.randomUUID(), UUID.randomUUID());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Chosen damage source no longer exists");
        }

        @Test
        @DisplayName("A next-damage choice also accepts a source another shield is still waiting for")
        void waitingSourceAccepted() {
            UUID sourceId = UUID.randomUUID();
            gameData.addWaitingDamageSource(sourceId, card("Shock"));
            var context = new PermanentChoiceContext.PreventNextDamageFromSourceChoice(alice.getId(), false, false,
                    null, false, false, null, null);

            continuation.validate(gameData, alice, context, sourceId);
        }

        @Test
        @DisplayName("The chosen source's shield is added and the answer ends with state-based actions")
        void shieldAdded() {
            UUID sourceId = UUID.randomUUID();
            when(damageSourceChoiceSupport.sourceCard(gameData, sourceId)).thenReturn(card("Goblin"));
            var context = new PermanentChoiceContext.PreventNextDamageFromSourceToYouAndYourCreaturesChoice(
                    alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, context, sourceId);

            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            assertThat(gameData.shields(PlayerSourceNextDamageShield.class))
                    .singleElement()
                    .satisfies(shield -> assertThat(shield.sourceId()).isEqualTo(sourceId));
        }
    }

    @Nested
    @DisplayName("A permanent chosen for an action done to it")
    class ChosenPermanentActions {

        private CloneService cloneService;
        private StateBasedActionService stateBasedActionService;
        private PopulateSupport populateSupport;
        private SoulbondSupport soulbondSupport;
        private ChosenPermanentActionContinuation continuation;
        private DestructionSupport destructionSupport;

        @BeforeEach
        void setUp() {
            destructionSupport = mock(DestructionSupport.class);
            cloneService = mock(CloneService.class);
            stateBasedActionService = mock(StateBasedActionService.class);
            populateSupport = mock(PopulateSupport.class);
            soulbondSupport = mock(SoulbondSupport.class);
            continuation = new ChosenPermanentActionContinuation(gameQueryService, mock(GameLogService.class),
                    cloneService, stateBasedActionService, mock(EquipSupport.class), mock(DurationClock.class),
                    mock(ExileSupport.class), mock(PermanentCounterSupport.class),
                    mock(PermanentRemovalService.class), populateSupport, soulbondSupport,
                    mock(BlightEffectHandler.class), mock(AttackLegalityService.class), destructionSupport);
        }

        @Test
        @DisplayName("A declined champion choice kills before it changes anything; a chosen creature doesn't")
        void declinedChampionKills() {
            var context = new PermanentChoiceContext.ChampionCreature(UUID.randomUUID(), alice.getId());

            assertThat(continuation.killsBeforeChangingAnything(context, null)).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(context, UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("A declined champion choice is never refused and sacrifices the champion")
        void declinedChampionSacrificesChampion() {
            Permanent champion = new Permanent(card("Changeling Hero"));
            when(gameQueryService.findPermanentById(gameData, champion.getId())).thenReturn(champion);
            var context = new PermanentChoiceContext.ChampionCreature(champion.getId(), alice.getId());

            continuation.validate(gameData, alice, context, null);
            Epilogue ending = continuation.apply(gameData, alice, context, null);

            verify(destructionSupport).sacrificeAndLog(gameData, champion, alice.getId());
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A declined champion choice whose champion is gone sacrifices nothing and closes the replay window")
        void declinedChampionGone() {
            gameData.deathReplacementsCanRerunEffect = true;
            var context = new PermanentChoiceContext.ChampionCreature(UUID.randomUUID(), alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, context, null);

            verifyNoInteractions(destructionSupport);
            assertThat(gameData.deathReplacementsCanRerunEffect).isFalse();
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A creature token that is gone is refused for populate")
        void goneTokenRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.Populate(alice.getId()), UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Chosen creature token no longer exists");
        }

        @Test
        @DisplayName("A soulbond partner is not looked up before the answer: an unpairable one pairs nothing")
        void soulbondNeverRefused() {
            var context = new PermanentChoiceContext.SoulbondChoosePartner(UUID.randomUUID(), alice.getId());
            UUID partnerId = UUID.randomUUID();

            continuation.validate(gameData, alice, context, partnerId);
            Epilogue ending = continuation.apply(gameData, alice, context, partnerId);

            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(soulbondSupport, never()).pair(any(), any(), any());
        }

        @Test
        @DisplayName("Populate copies the chosen token for the parked resolution")
        void populateCopies() {
            Permanent token = new Permanent(card("Soldier"));
            when(gameQueryService.findPermanentById(gameData, token.getId())).thenReturn(token);
            parkResolution();

            Epilogue ending = continuation.apply(gameData, alice, new PermanentChoiceContext.Populate(alice.getId()),
                    token.getId());

            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(populateSupport).createCopy(gameData, alice.getId(), token, gameData.pendingEffectResolutionEntry);
        }

        @Test
        @DisplayName("A clone copy that asks nothing more checks state-based actions and ends with the may queue")
        void cloneCopyEnds() {
            UUID chosenId = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice, new PermanentChoiceContext.CloneCopy(), chosenId);

            verify(cloneService).completeCloneEntry(gameData, chosenId);
            verify(stateBasedActionService).performStateBasedActions(gameData);
            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A clone copy that asks something more ends there, without state-based actions")
        void cloneCopyAsks() {
            UUID chosenId = UUID.randomUUID();
            awaitSomething();

            Epilogue ending = continuation.apply(gameData, alice, new PermanentChoiceContext.CloneCopy(), chosenId);

            verifyNoInteractions(stateBasedActionService);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("A permanent or player chosen for an effect's handler")
    class EffectCompletions {

        private GameOutcomeService gameOutcomeService;
        private PreventCombatDamageByTargetCreatureIfSharesColorWithChosenPermanentEffectHandler guardDogsHandler;
        private CipherSupport cipherSupport;
        private EffectCompletionChoiceContinuation continuation;

        @BeforeEach
        @SuppressWarnings("unchecked")
        void setUp() {
            gameOutcomeService = mock(GameOutcomeService.class);
            guardDogsHandler =
                    mock(PreventCombatDamageByTargetCreatureIfSharesColorWithChosenPermanentEffectHandler.class);
            cipherSupport = mock(CipherSupport.class);
            continuation = new EffectCompletionChoiceContinuation(gameQueryService, gameOutcomeService,
                    cipherSupport, mock(TeachSupport.class),
                    mock(PutSacrificedPermanentCountersAndAttachEquipmentEffectHandler.class),
                    mock(PutCounterOnEitherTargetPermanentEffectHandler.class),
                    mock(AttachTargetAuraToAnotherPermanentOfSameTypeEffectHandler.class),
                    mock(MeldWithNamedCreatureEffectHandler.class), mock(BalduvianWarlordEffectHandler.class),
                    mock(CreateTokenCopyOfChosenPermanentYouControlEffectHandler.class),
                    mock(GainControlOfDefendingPlayerCreatureAndAttackEffectHandler.class),
                    mock(ChooseDamageSourceEffectHandler.class), mock(ChoosePlayerEffectHandler.class),
                    mock(CreateTokenCopyOfChosenCreatureEffectHandler.class), guardDogsHandler,
                    mock(TokenCopySupport.class), mock(ObjectProvider.class));
        }

        @Test
        @DisplayName("Eumidian Wastewaker refuses a permanent when it isn't that player's turn to choose")
        void wastewakerRefusedWhenNotThatPlayersPick() {
            gameData.eumidianWastewaker.active = true;
            gameData.eumidianWastewaker.currentPlayerId = bob.getId();

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.EumidianWastewakerSacrifice(alice.getId()), UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No pending Eumidian Wastewaker sacrifice choice");
        }

        @Test
        @DisplayName("Eumidian Wastewaker records the chosen permanent without sacrificing it")
        void wastewakerRecords() {
            UUID chosenId = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice,
                    new PermanentChoiceContext.EumidianWastewakerSacrifice(alice.getId()), chosenId);

            assertThat(gameData.eumidianWastewaker.chosenSacrificeIds).containsExactly(chosenId);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("The chosen loss replacement is applied for the losing player")
        void lossReplacementApplied() {
            UUID replacementId = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, bob,
                    new PermanentChoiceContext.LossReplacementChoice(alice.getId(), LossReason.values()[0].name()),
                    replacementId);

            verify(gameOutcomeService).applyChosenLossReplacement(gameData, alice.getId(), replacementId,
                    LossReason.values()[0]);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("Guard Dogs' handler refusal is the answer's refusal")
        void guardDogsRefusal() {
            UUID chosenId = UUID.randomUUID();
            doThrow(new IllegalStateException("no")).when(guardDogsHandler).checkChoice(gameData, chosenId);

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.GuardDogsPermanentChoice(alice.getId()), chosenId))
                    .hasMessage("no");
        }

        @Test
        @DisplayName("A cipher spell is encoded on the chosen creature and the answer ends with state-based actions")
        void cipherEncodes() {
            UUID creatureId = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice, new PermanentChoiceContext.CipherEncode(),
                    creatureId);

            verify(cipherSupport).encode(gameData, creatureId);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("A permanent chosen in the middle of a resolving effect")
    class ResolutionSteps {

        private RemoveCounterFromChosenOwnPermanentEffectHandler removeCounterHandler;
        private RedHerringExchangeEffectHandler redHerringHandler;
        private TurnOwnCreatureFaceUpEffectHandler turnFaceUpHandler;
        private ExploreEffectHandler exploreEffectHandler;
        private RingTemptsYouEffectHandler ringTemptsYouEffectHandler;
        private InputCompletionService inputCompletionService;
        private ResolutionStepChoiceContinuation continuation;

        @BeforeEach
        @SuppressWarnings("unchecked")
        void setUp() {
            ringTemptsYouEffectHandler = mock(RingTemptsYouEffectHandler.class);
            inputCompletionService = mock(InputCompletionService.class);
            ObjectProvider<InputCompletionService> completion = mock(ObjectProvider.class);
            when(completion.getObject()).thenReturn(inputCompletionService);
            removeCounterHandler = mock(RemoveCounterFromChosenOwnPermanentEffectHandler.class);
            redHerringHandler = mock(RedHerringExchangeEffectHandler.class);
            turnFaceUpHandler = mock(TurnOwnCreatureFaceUpEffectHandler.class);
            exploreEffectHandler = mock(ExploreEffectHandler.class);
            continuation = new ResolutionStepChoiceContinuation(exploreEffectHandler,
                    mock(ChangeTargetOfTargetSpellToSourceEffectHandler.class),
                    mock(DrawDiscardAndConniveEffectHandler.class),
                    mock(GrantKeywordToChosenCreatureUntilEndOfTurnEffectHandler.class),
                    mock(PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffectHandler.class),
                    ringTemptsYouEffectHandler, mock(CreateTokenCopyOfTargetPermanentEffectHandler.class),
                    mock(EachFightsADifferentOneEffectHandler.class),
                    mock(CreateTokenAttachedToTargetEffectHandler.class), turnFaceUpHandler, removeCounterHandler,
                    mock(RemoveAllMireCountersFromChosenLandEffectHandler.class), redHerringHandler,
                    mock(ZndrsplatsJudgmentEffectHandler.class),
                    mock(RevealUntilCardPredicateRestOnBottomRandomEffectHandler.class),
                    mock(DemonstrateEffectHandler.class), completion);
        }

        @Test
        @DisplayName("The Ring-bearer is chosen, the tempting effect goes on at once, then the answer ends keeping passes")
        void ringBearerResumesThenEnds() {
            var context = new PermanentChoiceContext.RingBearerChoice(alice.getId());
            UUID chosenId = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice, context, chosenId);

            var order = org.mockito.Mockito.inOrder(ringTemptsYouEffectHandler, inputCompletionService);
            order.verify(ringTemptsYouEffectHandler).completeChoice(gameData, chosenId, context);
            order.verify(inputCompletionService).resumeParkedResolutionThen(gameData, Epilogue.NONE);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A fight pairing is refused once no resolution waits for it")
        void fightPairingWithoutResolutionRefused() {
            var pairing = new PermanentChoiceContext.FightPairing(null, UUID.randomUUID(), true, List.of(),
                    List.of(), List.of(), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, pairing, UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No effect is waiting for a fight pairing");
        }

        @Test
        @DisplayName("Turning a face-down permanent up checks the creature-only restriction before the answer")
        void turnFaceUpChecked() {
            UUID chosenId = UUID.randomUUID();

            continuation.validate(gameData, alice, new PermanentChoiceContext.TurnOwnCreatureFaceUp(true), chosenId);

            verify(turnFaceUpHandler).checkChoice(gameData, chosenId, true);
        }

        @Test
        @DisplayName("The explore order goes on with the chosen creature, keeping priority passes")
        void exploreKeepsPasses() {
            var context = new PermanentChoiceContext.ExploreOrderChoice(null, List.of(UUID.randomUUID()));
            UUID chosenId = context.candidateIds().getFirst();

            Epilogue ending = continuation.apply(gameData, alice, context, chosenId);

            verify(exploreEffectHandler).completeOrderChoice(gameData, chosenId, context);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A counter removal that asks which kind of counter ends there")
        void counterKindAsked() {
            var context = new PermanentChoiceContext.RemoveCounterFromChosenOwnPermanent(
                    new PermanentIsCreaturePredicate());
            awaitSomething();

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID())).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A counter removal with nothing parked still ends, resuming the game instead of wedging it")
        void counterRemovalWithoutResolutionEnds() {
            var context = new PermanentChoiceContext.RemoveCounterFromChosenOwnPermanent(
                    new PermanentIsCreaturePredicate());

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Red Herring ends with the may queue unless the exchange asks something more")
        void redHerringConditional() {
            var context = new PermanentChoiceContext.RedHerringExchange(card("Red Herring"), alice.getId());

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            awaitSomething();
            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID())).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("A choice recorded on the resolving entry")
    class ResolvingEntryChoices {

        private ResolvingEntryChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            continuation = new ResolvingEntryChoiceContinuation(mock(PlayerInputService.class));
        }

        @Test
        @DisplayName("Is refused when no resolution is parked for it")
        void refusedWithoutResolution() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.ChosenPermanentReference(), UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No effect is waiting for this choice");
        }

        @Test
        @DisplayName("Records the chosen permanent on the parked entry, which then resumes")
        void recordsChosenPermanent() {
            parkResolution();
            UUID chosenId = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice,
                    new PermanentChoiceContext.ChosenPermanentReference(), chosenId);

            assertThat(gameData.pendingEffectResolutionEntry.getChosenPermanentId()).isEqualTo(chosenId);
            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
        }
    }

    @Test
    @DisplayName("A face-up copy choice is completed and ends keeping the special action's priority passes")
    void turnFaceUpCopyEnds() {
        TurnFaceUpCopyService service = mock(TurnFaceUpCopyService.class);
        var context = new PermanentChoiceContext.TurnFaceUpCopy(UUID.randomUUID(), alice.getId(), true);
        UUID chosenId = UUID.randomUUID();

        Epilogue ending = new TurnFaceUpCopyContinuation(service).apply(gameData, alice, context, chosenId);

        verify(service).completeChoice(gameData, context.sourcePermanentId(), alice.getId(), chosenId, true);
        assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
    }
}
