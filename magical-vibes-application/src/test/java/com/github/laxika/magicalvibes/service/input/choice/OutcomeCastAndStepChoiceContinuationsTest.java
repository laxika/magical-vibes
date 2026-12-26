package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOptionEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerChoosesPlanarModeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PrisonersDilemmaEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RedistributePlayerLifeTotalsSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ToymakersTrapEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnlockControlledRoomDoorEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VentureIntoDungeonEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VoteEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VotingSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ZndrsplatsJudgmentEffectHandler;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.MultiPermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Outcome, vote, cast, guess, life, division and effect step choice continuations")
class OutcomeCastAndStepChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;
    private GameLogService gameLogService;
    private PlayerInputService playerInputService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
        gameLogService = mock(GameLogService.class);
        playerInputService = mock(PlayerInputService.class);
    }

    private static ListAnswer answer(ChoiceContext context, List<String> keys, String key) {
        return ListAnswer.of(new PendingInteraction.ColorChoice(UUID.randomUUID(), null, null, context, keys,
                "Choose"), key);
    }

    private static ListAnswer answer(ChoiceContext context, String key) {
        return answer(context, List.of(key), key);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(bean);
        return provider;
    }

    private GameData.SpellCastReplay castBy(Player player) {
        Card spell = card("Spell");
        return new GameData.SpellCastReplay(player, CastRequest.forCard(spell.getId()).build(), spell.getId(),
                null, null, null, null, false, null);
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    @Nested
    @DisplayName("A choice every player makes in turn")
    class Outcomes {

        private VoteEffectHandler voteEffectHandler;
        private ChooseOptionEffectHandler chooseOptionEffectHandler;
        private OutcomeChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            voteEffectHandler = mock(VoteEffectHandler.class);
            chooseOptionEffectHandler = mock(ChooseOptionEffectHandler.class);
            continuation = new OutcomeChoiceContinuation(voteEffectHandler, chooseOptionEffectHandler,
                    mock(PrisonersDilemmaEffectHandler.class), mock(ZndrsplatsJudgmentEffectHandler.class),
                    mock(EachPlayerChoosesPlanarModeEffectHandler.class));
        }

        @Test
        @DisplayName("The last vote is counted for the answering player and the answer ends with the may queue")
        void lastVoteEnds() {
            var vote = new ChoiceContext.VoteChoice(alice.getId(), List.of(), List.of(), List.of("Grace"), false,
                    "Council");

            Epilogue ending = continuation.apply(gameData, bob, vote, answer(vote, "Grace"));

            verify(voteEffectHandler).completeVote(gameData, bob.getId(), "Grace", vote);
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("An answer that asks the next player ends with nothing more")
        void nextPlayerAskedEndsWithNothing() {
            var option = new ChoiceContext.OptionChoice(List.of(bob.getId()), List.of(), List.of("Left", "Right"),
                    "Source");
            awaitSomething();

            Epilogue ending = continuation.apply(gameData, alice, option, answer(option, "Left"));

            verify(chooseOptionEffectHandler).completeChoice(gameData, alice.getId(), "Left", option);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("Voting an additional time")
    class AdditionalVote {

        private VotingSupport votingSupport;
        private InteractionHandlerRegistry interactionHandlerRegistry;
        private ChoiceContinuationRegistry choiceContinuationRegistry;
        private MultiPermanentChoiceHandlerService multiPermanentChoiceHandlerService;
        private AdditionalVoteContinuation continuation;

        @BeforeEach
        void setUp() {
            votingSupport = mock(VotingSupport.class);
            interactionHandlerRegistry = mock(InteractionHandlerRegistry.class);
            choiceContinuationRegistry = mock(ChoiceContinuationRegistry.class);
            multiPermanentChoiceHandlerService = mock(MultiPermanentChoiceHandlerService.class);
            continuation = new AdditionalVoteContinuation(votingSupport, interactionHandlerRegistry,
                    choiceContinuationRegistry, provider(multiPermanentChoiceHandlerService));
        }

        @Test
        @DisplayName("A held word vote is made awaited again and given its held answer")
        void heldWordVoteIsAnsweredAgain() {
            var heldVote = new PendingInteraction.ColorChoice(alice.getId(), null, null,
                    new ChoiceContext.VoteChoice(alice.getId(), List.of(), List.of(), List.of("Grace"), false, "C"),
                    List.of("Grace"), "Vote");
            var offer = new ChoiceContext.AdditionalVoteChoice(alice.getId(), heldVote, "Grace", List.of(), "C");
            when(votingSupport.recordAdditionalVoteDecision(gameData, offer, true)).thenReturn(heldVote);

            Epilogue ending = continuation.apply(gameData, alice, offer,
                    answer(offer, ChoiceContext.AdditionalVoteChoice.OPTIONS,
                            ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN));

            verify(interactionHandlerRegistry).beginWithoutPrompt(gameData, heldVote);
            verify(choiceContinuationRegistry).completeList(gameData, alice, heldVote, "Grace");
            verifyNoInteractions(multiPermanentChoiceHandlerService);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A held object vote is given its held ids when the voter goes on voting")
        void heldObjectVoteIsAnsweredAgain() {
            UUID chosen = UUID.randomUUID();
            var heldVote = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(chosen), 1,
                    new MultiPermanentChoiceContext.TapChosenPermanents("C"), "Vote");
            var offer = new ChoiceContext.AdditionalVoteChoice(alice.getId(), heldVote, null, List.of(chosen), "C");
            when(votingSupport.recordAdditionalVoteDecision(gameData, offer, false)).thenReturn(heldVote);

            continuation.apply(gameData, alice, offer, answer(offer, ChoiceContext.AdditionalVoteChoice.OPTIONS,
                    ChoiceContext.AdditionalVoteChoice.CONTINUE));

            verify(multiPermanentChoiceHandlerService).handleMultiplePermanentsChosen(gameData, alice,
                    List.of(chosen));
            verifyNoInteractions(choiceContinuationRegistry);
        }
    }

    @Nested
    @DisplayName("A cast or activation's question")
    class CastAndActivation {

        private SpellCastingService spellCastingService;
        private CastSessionService castSessionService;
        private AbilityActivationService abilityActivationService;
        private CastChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            spellCastingService = mock(SpellCastingService.class);
            castSessionService = mock(CastSessionService.class);
            abilityActivationService = mock(AbilityActivationService.class);
            continuation = new CastChoiceContinuation(provider(spellCastingService), provider(castSessionService),
                    provider(abilityActivationService));
        }

        @Test
        @DisplayName("Only the player making the cast may name the cost a resolution cast pays")
        void alternativeCostOnlyFromCaster() {
            var cost = new ChoiceContext.CastAlternativeCostChoice(castBy(alice), card("Spell"));

            assertThatThrownBy(() -> continuation.validate(gameData, bob, cost, answer(cost, "MANA")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not your choice");
        }

        @Test
        @DisplayName("A cast step's hidden answer key can't be chosen")
        void castStepHiddenKeyRefused() {
            var step = new ChoiceContext.CastStepChoice(castBy(alice), com.github.laxika.magicalvibes.model.CastStep.KICKER,
                    null, Map.of("Kick", 1, ChoiceContext.CastStepChoice.COST_POSITION, 0), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, step,
                    answer(step, ChoiceContext.CastStepChoice.COST_POSITION)))
                    .isInstanceOf(IllegalArgumentException.class);
            continuation.validate(gameData, alice, step, answer(step, "Kick"));
        }

        @Test
        @DisplayName("A forage answer is refused when no activation of the player waits on it")
        void forageWithoutPendingActivationRefused() {
            var forage = new ChoiceContext.ActivatedAbilityForageCostChoice(alice.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, forage,
                    answer(forage, "Sacrifice a Food")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No pending activation");
        }

        @Test
        @DisplayName("Each answer is handed to the cast or activation made again, which ends itself")
        void answersAreHandedOn() {
            var cost = new ChoiceContext.CastAlternativeCostChoice(castBy(alice), card("Spell"));
            var counterType = new ChoiceContext.CastCounterTypeChoice(castBy(alice));
            var group = new ChoiceContext.CastTargetGroupChoice(castBy(alice), java.util.Map.of("Red", 3));
            var forage = new ChoiceContext.ActivatedAbilityForageCostChoice(alice.getId());
            var kind = new ChoiceContext.ActivationCounterKindChoice(List.of(CounterType.PLUS_ONE_PLUS_ONE));

            assertThat(continuation.apply(gameData, alice, cost, answer(cost, "FREE"))).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, counterType, answer(counterType, "CHARGE")))
                    .isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, group, answer(group, "Red"))).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, forage, answer(forage, "Sacrifice a Food")))
                    .isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, kind, answer(kind, "+1/+1"))).isEqualTo(Epilogue.NONE);

            verify(spellCastingService).completeCastAlternativeCostChoice(gameData, "FREE", cost);
            verify(spellCastingService).completeCastCounterTypeChoice(gameData, counterType, "CHARGE");
            verify(spellCastingService).completeCastTargetGroupChoice(gameData, group, "Red");
            verify(abilityActivationService).handleForageCostChosen(gameData, alice, true);
            verify(abilityActivationService).handleCounterCostKindChosen(gameData, alice, kind, "+1/+1");
        }
    }

    @Nested
    @DisplayName("A guess")
    class Guesses {

        private ToymakersTrapEffectHandler toymakersTrapEffectHandler;
        private GuessChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            toymakersTrapEffectHandler = mock(ToymakersTrapEffectHandler.class);
            continuation = new GuessChoiceContinuation(gameLogService, playerInputService,
                    toymakersTrapEffectHandler);
        }

        @Test
        @DisplayName("A right mana value guess offers no free cast and ends with the may queue")
        void rightGuessEnds() {
            Card selected = card("Bear");
            selected.setManaCost("{1}{G}");
            var guess = new ChoiceContext.MasterOfPredicamentsGuessChoice(alice.getId(), card("Master"), selected,
                    4, null);

            Epilogue ending = continuation.apply(gameData, bob, guess,
                    answer(guess, List.of("Greater than 4", "4 or less"), "4 or less"));

            assertThat(gameData.pendingMayAbilities).isEmpty();
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("A wrong mana value guess offers the chosen card to cast for free")
        void wrongGuessOffersFreeCast() {
            Card selected = card("Bear");
            selected.setManaCost("{1}{G}");
            var guess = new ChoiceContext.MasterOfPredicamentsGuessChoice(alice.getId(), card("Master"), selected,
                    4, null);

            Epilogue ending = continuation.apply(gameData, bob, guess,
                    answer(guess, List.of("Greater than 4", "4 or less"), "Greater than 4"));

            assertThat(gameData.pendingMayAbilities).hasSize(1);
            verify(playerInputService).processNextMayAbility(gameData);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Toymaker's Trap's number and guess go to its handler, which ends them")
        void toymakersTrapNumbers() {
            var number = new ChoiceContext.ToymakersTrapChoice(alice.getId(), UUID.randomUUID(), card("Trap"),
                    null, 0, false);
            var guess = new ChoiceContext.ToymakersTrapChoice(alice.getId(), UUID.randomUUID(), card("Trap"),
                    bob.getId(), 3, true);

            assertThat(continuation.apply(gameData, alice, number, answer(number, "3"))).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, bob, guess, answer(guess, "2"))).isEqualTo(Epilogue.NONE);

            verify(toymakersTrapEffectHandler).completeNumberChoice(gameData, number, 3);
            verify(toymakersTrapEffectHandler).completeGuess(gameData, guess, 2);
        }
    }

    @Nested
    @DisplayName("A life total choice")
    class LifeChoices {

        private RedistributePlayerLifeTotalsSupport redistribution;
        private LifeSupport lifeSupport;
        private BattlefieldEntryService battlefieldEntryService;
        private LifeChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            redistribution = mock(RedistributePlayerLifeTotalsSupport.class);
            lifeSupport = mock(LifeSupport.class);
            battlefieldEntryService = mock(BattlefieldEntryService.class);
            continuation = new LifeChoiceContinuation(redistribution, gameQueryService, lifeSupport, gameLogService,
                    battlefieldEntryService);
        }

        @Test
        @DisplayName("New life totals are asked about death replacements first and end with the may queue")
        void redistributionKillsFirst() {
            Map<String, Map<UUID, Integer>> choices = Map.of("Swap", Map.of(alice.getId(), 5));
            var context = new ChoiceContext.RedistributePlayerLifeTotalsChoice(choices);
            ListAnswer swap = answer(context, "Swap");

            assertThat(continuation.killsBeforeChangingAnything(context, swap)).isTrue();
            assertThat(continuation.apply(gameData, alice, context, swap)).isEqualTo(Epilogue.FINISH);
            verify(redistribution).applyChoice(gameData, "Swap", choices);
        }

        @Test
        @DisplayName("Paying no life as a permanent enters asks no death replacement and pays nothing")
        void payingNothingDoesNotKill() {
            Card artifact = card("Processor");
            Permanent permanent = new Permanent(artifact);
            var context = new ChoiceContext.PayAnyAmountOfLifeAsEnters(permanent.getId(), alice.getId(), artifact,
                    null, true, 0, false);
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
            ListAnswer zero = answer(context, List.of("0", "3"), "0");

            assertThat(continuation.killsBeforeChangingAnything(context, zero)).isFalse();
            Epilogue ending = continuation.apply(gameData, alice, context, zero);

            assertThat(permanent.getChosenNumber()).isEqualTo(0);
            verifyNoInteractions(lifeSupport);
            verify(battlefieldEntryService).processCreatureETBEffects(gameData, alice.getId(), artifact, null, true,
                    0, false);
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("Paying life as a permanent enters is asked about death replacements first and pays it")
        void payingLifeKillsFirst() {
            Card artifact = card("Processor");
            var context = new ChoiceContext.PayAnyAmountOfLifeAsEnters(UUID.randomUUID(), alice.getId(), artifact,
                    null, false, 0, false);
            ListAnswer three = answer(context, List.of("0", "3"), "3");
            gameData.deathReplacementsCanRerunEffect = true;

            assertThat(continuation.killsBeforeChangingAnything(context, three)).isTrue();
            continuation.apply(gameData, alice, context, three);

            verify(lifeSupport).applyLifePayment(gameData, alice.getId(), 3, "Processor");
            assertThat(gameData.deathReplacementsCanRerunEffect).isFalse();
        }
    }

    @Nested
    @DisplayName("A division's amount")
    class Divisions {

        private TriggerChoiceService triggerChoiceService;
        private StackedDividedDamageTriggerService stackedDividedDamageTriggerService;
        private CounterAssignmentContinuation continuation;
        private final UUID first = UUID.randomUUID();
        private final UUID second = UUID.randomUUID();

        @BeforeEach
        void setUp() {
            stackedDividedDamageTriggerService = mock(StackedDividedDamageTriggerService.class);
            triggerChoiceService = mock(TriggerChoiceService.class);
            continuation = new CounterAssignmentContinuation(gameLogService, playerInputService,
                    provider(triggerChoiceService),
                    provider(stackedDividedDamageTriggerService), provider(mock(CastSessionService.class)),
                    provider(mock(com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline.class)));
        }

        private ChoiceContext.CounterDistributionAssignment.Divided onStack(UUID stackEntryId) {
            return new ChoiceContext.CounterDistributionAssignment.AbilityOnStack(stackEntryId, card("Source"),
                    List.of());
        }

        private ChoiceContext.CounterDistributionAssignment division(Map<UUID, Integer> assigned, int next,
                                                                     boolean partial,
                                                                     ChoiceContext.CounterDistributionAssignment.Divided divided) {
            return new ChoiceContext.CounterDistributionAssignment(divided, CounterType.PLUS_ONE_PLUS_ONE,
                    List.of(first, second), assigned, 3, next, partial);
        }

        @Test
        @DisplayName("The last amount must make the division add up to its total")
        void lastAmountMustTotal() {
            var last = division(Map.of(first, 1), 1, false, onStack(UUID.randomUUID()));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, last, answer(last, "1")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Counter assignments must total 3");
            continuation.validate(gameData, alice, last, answer(last, "2"));
            continuation.validate(gameData, alice, division(Map.of(), 0, false, onStack(UUID.randomUUID())),
                    answer(last, "0"));
        }

        @Test
        @DisplayName("A division that may leave some out refuses nothing at all and more than the total")
        void partialDivisionBounds() {
            var last = division(Map.of(first, 0), 1, true, onStack(UUID.randomUUID()));

            assertThatThrownBy(() -> continuation.checkAssignment(last, 0))
                    .hasMessage("Counter assignments must not exceed 3");
            assertThatThrownBy(() -> continuation.checkAssignment(last, 4))
                    .hasMessage("Counter assignments must not exceed 3");
            continuation.checkAssignment(last, 2);
        }

        @Test
        @DisplayName("An amount before the last asks for the next target's amount")
        void nextTargetAsked() {
            var firstStep = division(Map.of(), 0, false, onStack(UUID.randomUUID()));

            Epilogue ending = continuation.apply(gameData, alice, firstStep, answer(firstStep, "1"));

            verify(playerInputService).beginCounterDistributionAssignmentChoice(eq(gameData), eq(alice.getId()),
                    eq(firstStep.withProgress(Map.of(first, 1), 1)));
            assertThat(ending).isEqualTo(Epilogue.NEXT_PROMPT);
        }

        @Test
        @DisplayName("The last amount for an ability already on the stack announces its division there")
        void stackedAbilityDivisionAnnounced() {
            UUID stackEntryId = UUID.randomUUID();
            var last = division(Map.of(first, 1), 1, false, onStack(stackEntryId));

            Epilogue ending = continuation.apply(gameData, alice, last, answer(last, "2"));

            verify(stackedDividedDamageTriggerService).announceDivision(gameData, stackEntryId,
                    Map.of(first, 1, second, 2));
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("The last amount for an ability waiting at the stack door gives it its division")
        void parkedAbilityDivisionChosen() {
            StackEntry parked = new StackEntry(new Card(), alice.getId());
            var last = division(Map.of(first, 1), 1, false,
                    new ChoiceContext.CounterDistributionAssignment.ParkedAbility(parked));

            Epilogue ending = continuation.apply(gameData, alice, last, answer(last, "2"));

            verify(triggerChoiceService).finish(gameData, parked, Map.of(first, 1, second, 2));
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }
    }

    @Nested
    @DisplayName("An effect step's choice")
    class EffectSteps {

        private TurnProgressionService turnProgressionService;
        private UnlockControlledRoomDoorEffectHandler roomDoors;
        private VentureIntoDungeonEffectHandler venture;
        private LibraryChoiceHandlerService libraryChoiceHandlerService;
        private EffectStepChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            turnProgressionService = mock(TurnProgressionService.class);
            roomDoors = mock(UnlockControlledRoomDoorEffectHandler.class);
            venture = mock(VentureIntoDungeonEffectHandler.class);
            libraryChoiceHandlerService = mock(LibraryChoiceHandlerService.class);
            continuation = new EffectStepChoiceContinuation(gameLogService, turnProgressionService, roomDoors,
                    provider(venture), provider(libraryChoiceHandlerService));
        }

        @Test
        @DisplayName("Storage Matrix's type resumes the untap step with only that type untapping")
        void storageMatrixResumesUntap() {
            var context = new ChoiceContext.StorageMatrixUntapChoice(alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "CREATURE"));

            verify(turnProgressionService).resumeStorageMatrixUntap(eq(gameData), eq(alice.getId()),
                    any(PermanentIsCreaturePredicate.class));
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A Room door that is no longer available is refused before anything changes")
        void unavailableDoorRefused() {
            var context = new ChoiceContext.UnlockRoomDoorChoice(card("Key"), alice.getId(), List.of(), false);
            org.mockito.Mockito.doThrow(new IllegalStateException("That Room door is no longer available"))
                    .when(roomDoors).checkChoice(gameData, "door", context);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "door")))
                    .hasMessage("That Room door is no longer available");
        }

        @Test
        @DisplayName("A venture choice puts the room's ability on the stack and the game goes on")
        void ventureEndsWithStateBasedActions() {
            var context = new ChoiceContext.VentureChoice(new com.github.laxika.magicalvibes.model.StackEntry(
                    card("Source"), alice.getId()), null, Map.of());

            Epilogue ending = continuation.apply(gameData, alice, context,
                    answer(context, "Tomb of Annihilation"));

            verify(venture).completeChoice(eq(gameData), any(ChoiceContext.VentureChoice.class),
                    eq("Tomb of Annihilation"));
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("Held-out cards go where the controller chose and the resolution resumes itself")
        void heldCardsResume() {
            var context = new ChoiceContext.HeldCardsZoneChoice(alice.getId(), List.of(card("Bear")));

            Epilogue ending = continuation.apply(gameData, alice, context,
                    answer(context, LibraryChoiceHandlerService.HELD_TO_HAND));

            verify(libraryChoiceHandlerService).completeHeldCardsZoneChoice(gameData, alice, context,
                    LibraryChoiceHandlerService.HELD_TO_HAND);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("A colour for a permanent")
    class PermanentColor {

        private BattlefieldEntryService battlefieldEntryService;
        private PermanentColorChoiceContinuation continuation;
        private PendingInteraction.ColorChoice prompt;
        private Permanent permanent;

        @BeforeEach
        void setUp() {
            battlefieldEntryService = mock(BattlefieldEntryService.class);
            continuation = new PermanentColorChoiceContinuation(gameQueryService, gameLogService, playerInputService,
                    battlefieldEntryService);
            permanent = new Permanent(card("Scarecrow"));
            prompt = new PendingInteraction.ColorChoice(alice.getId(), permanent.getId(), null,
                    new ChoiceContext.PermanentColorChoice(), List.of("WHITE", "RED"), "Choose a color.");
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
        }

        @Test
        @DisplayName("A key that names no colour is refused")
        void nonColourRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice, new ChoiceContext.PermanentColorChoice(),
                    ListAnswer.of(prompt, "PURPLE")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("The colour is recorded, the entering abilities trigger and the game goes on")
        void colourRecordedThenEntry() {
            Epilogue ending = continuation.apply(gameData, alice, new ChoiceContext.PermanentColorChoice(),
                    ListAnswer.of(prompt, "RED"));

            assertThat(permanent.getChosenColor()).isEqualTo(CardColor.RED);
            verify(battlefieldEntryService).processCreatureETBEffects(gameData, alice.getId(), permanent.getCard(),
                    null, false);
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("A colour for a permanent no longer there changes nothing and the game goes on")
        void permanentGone() {
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(null);

            Epilogue ending = continuation.apply(gameData, alice, new ChoiceContext.PermanentColorChoice(),
                    ListAnswer.of(prompt, "WHITE"));

            verify(battlefieldEntryService, org.mockito.Mockito.never()).processCreatureETBEffects(any(), any(),
                    any(), isNull(), eq(false));
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }
    }
}
