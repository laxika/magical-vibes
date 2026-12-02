package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdditionalSpellCostServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;

    private AdditionalSpellCostService svc;
    private GameData gd;
    private Permanent permanent;

    @BeforeEach
    void setUp() {
        svc = new AdditionalSpellCostService(gameQueryService, predicateEvaluationService);
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
        permanent = new Permanent(new Card());
    }

    @Nested
    @DisplayName("extractAndRemove")
    class ExtractAndRemove {

        @Test
        @DisplayName("A one-permanent sacrifice and a several-permanent sacrifice are extracted as separate costs")
        void splitsSingleAndMultipleSacrifices() {
            SacrificePermanentCost single = new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature");
            SacrificePermanentCost several = SacrificePermanentCost.of(2, new PermanentIsLandPredicate());
            List<CardEffect> effects = new ArrayList<>(List.of(several, single));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.sacrificePermanentCost()).isSameAs(single);
            assertThat(costs.sacrificeMultiplePermanentsCost()).isSameAs(several);
            assertThat(effects).isEmpty();
        }

        @Test
        @DisplayName("A several-permanent sacrifice alone leaves the one-permanent sacrifice empty")
        void multipleSacrificeAloneIsNotTheSingleSacrifice() {
            SacrificePermanentCost several = SacrificePermanentCost.of(3, new PermanentIsLandPredicate());

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(new ArrayList<>(List.of(several)));

            assertThat(costs.sacrificePermanentCost()).isNull();
            assertThat(costs.sacrificeMultiplePermanentsCost()).isSameAs(several);
        }

        @Test
        @DisplayName("An any-number return and a one-permanent return are extracted as separate costs")
        void splitsAnyNumberAndSingleReturns() {
            ReturnPermanentToHandCost anyNumber =
                    ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
            ReturnPermanentToHandCost single = new ReturnPermanentToHandCost(new PermanentIsCreaturePredicate());
            List<CardEffect> effects = new ArrayList<>(List.of(single, anyNumber));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.returnAnyNumberCost()).isSameAs(anyNumber);
            assertThat(costs.returnPermanentToHand()).isSameAs(single);
            assertThat(effects).isEmpty();
        }
    }

    @Nested
    @DisplayName("validateExilePermanentCost")
    class ValidateExilePermanentCost {

        private final ExilePermanentCost exileCreature =
                new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false);
        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        @Test
        @DisplayName("A spell's exile cost is paid with a matching permanent its caster controls")
        void matchingControlledPermanentIsTheOneExiled() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, exileCreature.filter()))
                    .thenReturn(true);

            assertThat(svc.validateExilePermanentCost(gd, player, spell, exileCreature, permanent.getId()))
                    .isSameAs(permanent);
        }

        @Test
        @DisplayName("A permanent that doesn't match the cost's filter can't pay it")
        void nonMatchingPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, exileCreature.filter()))
                    .thenReturn(false);

            assertThatThrownBy(() -> svc.validateExilePermanentCost(gd, player, spell, exileCreature,
                    permanent.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("a creature");
        }

        @Test
        @DisplayName("A permanent another player controls can't pay it")
        void opponentsPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(UUID.randomUUID());

            assertThatThrownBy(() -> svc.validateExilePermanentCost(gd, player, spell, exileCreature,
                    permanent.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("you control");
        }
    }

    @Nested
    @DisplayName("validateReturnPermanentToHandCost")
    class ValidateReturnPermanentToHandCost {

        @Test
        @DisplayName("A spell's return cost of several permanents is refused: a spell returns one")
        void severalPermanentsAreRefused() {
            Card spell = new Card();
            spell.setName("Test Spell");
            ReturnPermanentToHandCost two = ReturnPermanentToHandCost.youControl(
                    2, new PermanentIsLandPredicate(), "lands you control");

            assertThatThrownBy(() -> svc.validateReturnPermanentToHandCost(
                    gd, new Player(UUID.randomUUID(), "Player1"), spell, two, permanent.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("returns one permanent");
        }
    }

    @Nested
    @DisplayName("validateReturnAnyNumberOfPermanentsToHandCost")
    class ValidateReturnAnyNumberOfPermanentsToHandCost {

        private final ReturnPermanentToHandCost anyNumber =
                ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        @Test
        @DisplayName("Returning no permanents is a legal payment")
        void zeroPermanentsIsLegal() {
            assertThat(svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, spell, anyNumber, List.of()))
                    .isEmpty();
        }

        @Test
        @DisplayName("Matching permanents the caster controls are returned in the order chosen")
        void matchingControlledPermanentsAreReturned() {
            Permanent other = new Permanent(new Card());
            for (Permanent p : List.of(permanent, other)) {
                when(gameQueryService.findPermanentById(gd, p.getId())).thenReturn(p);
                when(gameQueryService.findPermanentController(gd, p.getId())).thenReturn(player.getId());
                when(predicateEvaluationService.matchesPermanentPredicate(gd, p, anyNumber.filter())).thenReturn(true);
            }

            assertThat(svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, spell, anyNumber,
                    List.of(other.getId(), permanent.getId()))).containsExactly(other, permanent);
        }

        @Test
        @DisplayName("A permanent that doesn't match the cost's filter can't be returned")
        void nonMatchingPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, anyNumber.filter()))
                    .thenReturn(false);

            assertThatThrownBy(() -> svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, spell, anyNumber,
                    List.of(permanent.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("does not match");
        }
    }

    @Nested
    @DisplayName("removableCostCounters")
    class RemovableCostCounters {

        @Test
        @DisplayName("A cost of any kind counts every removable counter")
        void anyKindCountsEveryRemovableCounter() {
            when(gameQueryService.removableCounterTotal(gd, permanent)).thenReturn(4);

            assertThat(svc.removableCostCounters(gd, permanent, null)).isEqualTo(4);
        }

        @Test
        @DisplayName("A cost of one kind counts only that kind's removable counters")
        void oneKindCountsThatKind() {
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.LOYALTY)).thenReturn(3);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.LOYALTY)).isEqualTo(3);
        }

        @Test
        @DisplayName("A cost of one kind counts no locked stun counter")
        void lockedStunCountersDontCount() {
            permanent.setCounterCount(CounterType.STUN, 2);
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.STUN)).thenReturn(0);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.STUN)).isZero();
        }

        @Test
        @DisplayName("ANY counts the removable +1/+1 and -1/-1 counters")
        void anyCountsPlusOneAndMinusOneCounters() {
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.MINUS_ONE_MINUS_ONE)).thenReturn(1);
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.PLUS_ONE_PLUS_ONE)).thenReturn(2);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.ANY)).isEqualTo(3);
        }
    }
}
