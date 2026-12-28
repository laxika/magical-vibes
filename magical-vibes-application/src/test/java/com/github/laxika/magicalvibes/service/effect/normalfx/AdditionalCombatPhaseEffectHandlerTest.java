package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.UpcomingPhase;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdditionalCombatPhaseEffectHandlerTest {

    @Mock
    private GameLogService gameLogService;
    private AdditionalCombatPhaseEffectHandler handler;
    private GameData gd;
    private UUID player1Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        handler = new AdditionalCombatPhaseEffectHandler(gameLogService);
    }

    private void resolve(AdditionalCombatPhaseEffect effect) {
        Card card = new Card();
        card.setName("Extra combat");
        card.setType(CardType.SORCERY);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, player1Id, card.getName(),
                List.<CardEffect>of(effect), 0);
        handler.resolve(gd, entry, effect);
    }

    private void verifyLog(String text) {
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals(text)));
    }

    @Nested
    @DisplayName("Combat phases followed by main phases")
    class FollowedByMainPhase {

        @Test
        @DisplayName("Adds one additional combat/main phase pair")
        void addsOnePair() {
            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1));

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(1);
            verifyLog("After this main phase, there is an additional combat phase followed by an additional main phase.");
        }

        @Test
        @DisplayName("Adds multiple pairs and stacks with pairs already queued")
        void addsAndStacksPairs() {
            PhaseFixtures.addCombatMainPhasePairs(gd, 1);

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(3));

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(4);
            verifyLog("After this main phase, there are 3 additional combat phases followed by additional main phases.");
        }

        @Test
        @DisplayName("\"After this main phase\" adds nothing outside a main phase")
        void mainPhaseOnlyEffectDoesNothingDuringCombat() {
            gd.currentStep = TurnStep.BEGINNING_OF_COMBAT;

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1).afterThisMainPhase());

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();
        }

        @Test
        @DisplayName("Added in the precombat main phase, the turn's own combat still follows")
        void precombatInsertionPreservesTheOrdinaryCombat() {
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1).afterThisMainPhase());

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(1);
            assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(TurnStep.BEGINNING_OF_COMBAT,
                    TurnStep.POSTCOMBAT_MAIN, TurnStep.BEGINNING_OF_COMBAT, TurnStep.POSTCOMBAT_MAIN, TurnStep.END_STEP);
        }

        @Test
        @DisplayName("After the second main phase: from the first main phase the pair waits for the second")
        void afterSecondMainPhaseWaitsFromFirstMain() {
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1).afterTheSecondMainPhase());

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(1);
            assertThat(gd.turnRecords.upcomingPhases.phases()).extracting(UpcomingPhase::firstStep, UpcomingPhase::added)
                    .containsExactly(Tuple.tuple(TurnStep.BEGINNING_OF_COMBAT, false),
                            Tuple.tuple(TurnStep.POSTCOMBAT_MAIN, false),
                            Tuple.tuple(TurnStep.BEGINNING_OF_COMBAT, true),
                            Tuple.tuple(TurnStep.POSTCOMBAT_MAIN, true),
                            Tuple.tuple(TurnStep.END_STEP, false));
            verifyLog("After the second main phase this turn, there is an additional combat phase followed by an additional main phase.");
        }

        @Test
        @DisplayName("After the second main phase: adds nothing once a later main phase has begun")
        void afterSecondMainPhaseDoesNothingLater() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
            PhaseFixtures.addCombatMainPhasePairs(gd, 1);
            gd.turnRecords.upcomingPhases.enterNext(TurnStep.POSTCOMBAT_MAIN);
            gd.turnRecords.upcomingPhases.enterNext(TurnStep.END_OF_COMBAT);

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1).afterTheSecondMainPhase());

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();
        }

        @Test
        @DisplayName("What waits for the second main phase follows an added main phase that becomes the second, with its combat's effects")
        void waitsForTheAddedMainPhaseThatBecomesTheSecond() {
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;
            UntapPermanentsEffect waiting = new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you()));

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1, waiting).afterTheSecondMainPhase());
            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT))
                    .extracting(delayed -> delayed.referents().combatPhase()).containsExactly(2);
            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1));
            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1));

            assertThat(gd.turnRecords.upcomingPhases.phases()).extracting(UpcomingPhase::firstStep, UpcomingPhase::added)
                    .startsWith(Tuple.tuple(TurnStep.BEGINNING_OF_COMBAT, true),
                            Tuple.tuple(TurnStep.POSTCOMBAT_MAIN, true),
                            Tuple.tuple(TurnStep.BEGINNING_OF_COMBAT, true),
                            Tuple.tuple(TurnStep.POSTCOMBAT_MAIN, true),
                            Tuple.tuple(TurnStep.BEGINNING_OF_COMBAT, true));
            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT))
                    .extracting(delayed -> delayed.referents().combatPhase()).containsExactly(2);
        }

        @Test
        @DisplayName("The combat added last comes first (CR 500.8)")
        void laterAddedCombatComesBeforeEarlierOne() {
            UntapPermanentsEffect first = new UntapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                    new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                            new PermanentAttackedThisTurnPredicate()))));
            UntapPermanentsEffect second = new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you()));

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1, first));
            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(1, second));

            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT))
                    .extracting(delayed -> delayed.ability().effects().getFirst().effect(),
                            delayed -> delayed.referents().combatPhase())
                    .containsExactlyInAnyOrder(Tuple.tuple(first, 2), Tuple.tuple(second, 1));
        }

        @Test
        @DisplayName("Queues the beginning-of-combat effect for each added combat")
        void queuesBeginningEffectForEachAdditionalCombat() {
            UntapPermanentsEffect beginningEffect = new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you()));

            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(2, beginningEffect));

            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT)).hasSize(2)
                    .extracting(delayed -> delayed.referents().combatPhase())
                    .containsExactly(1, 2);
            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT))
                    .allMatch(delayed -> delayed.ability().effects().getFirst().effect().equals(beginningEffect));
        }
    }

    @Nested
    @DisplayName("Combat phases with no main phase between them")
    class CombatOnly {

        @Test
        @DisplayName("Resolved during combat, the combat phase comes when this combat phase ends")
        void duringCombatQueuesAfterThisCombat() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;

            resolve(new AdditionalCombatPhaseEffect(1));

            assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
            verifyLog("After this phase, there is an additional combat phase.");
        }

        @Test
        @DisplayName("Resolved in the postcombat main phase, the combat phases come next and then the end step")
        void postcombatMainQueuesAfterMainThenEndStep() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;

            resolve(new AdditionalCombatPhaseEffect(2).afterThisMainPhase());

            assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(2);
            assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(TurnStep.BEGINNING_OF_COMBAT,
                    TurnStep.BEGINNING_OF_COMBAT, TurnStep.END_STEP);
            verifyLog("After this main phase, there are 2 additional combat phases.");
        }

        @Test
        @DisplayName("Resolved in the precombat main phase, the combat phases run back to back with the turn's own")
        void precombatMainQueuesWithTheOrdinaryCombat() {
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;

            resolve(new AdditionalCombatPhaseEffect(2).afterThisMainPhase());

            assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(2);
            assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(TurnStep.BEGINNING_OF_COMBAT,
                    TurnStep.BEGINNING_OF_COMBAT, TurnStep.BEGINNING_OF_COMBAT, TurnStep.POSTCOMBAT_MAIN,
                    TurnStep.END_STEP);
        }

        @Test
        @DisplayName("\"After this main phase\" adds nothing outside a main phase")
        void afterThisMainPhaseDoesNothingDuringCombat() {
            gd.currentStep = TurnStep.COMBAT_DAMAGE;

            resolve(new AdditionalCombatPhaseEffect(1).afterThisMainPhase());

            assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
            verify(gameLogService, never()).append(eq(gd), any(GameLogEntry.class));
        }

        @Test
        @DisplayName("Created while additional upkeep steps wait after combat, it comes first (CR 500.8)")
        void comesBeforeUpkeepStepsCreatedEarlier() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            PhaseFixtures.addUpkeepSteps(gd, 1);

            resolve(new AdditionalCombatPhaseEffect(1));

            assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(TurnStep.BEGINNING_OF_COMBAT,
                    TurnStep.UPKEEP, TurnStep.POSTCOMBAT_MAIN, TurnStep.END_STEP);
        }

        @Test
        @DisplayName("Does nothing when count is zero or less")
        void doesNothingWhenCountNotPositive() {
            resolve(new AdditionalCombatPhaseEffect(0));
            resolve(AdditionalCombatPhaseEffect.followedByMainPhase(-1));

            assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();
            verify(gameLogService, never()).append(eq(gd), any(GameLogEntry.class));
        }

        @Test
        @DisplayName("Can't be placed after the second main phase without a main phase of its own")
        void afterSecondMainPhaseNeedsMainPhase() {
            assertThatThrownBy(() -> new AdditionalCombatPhaseEffect(1).afterTheSecondMainPhase())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
