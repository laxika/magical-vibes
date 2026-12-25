package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("SelectionCount")
class SelectionCountTest {

    @Nested
    @DisplayName("Which answer sizes it allows")
    class Allows {

        @Test
        @DisplayName("Up to a maximum allows none through the maximum and nothing more")
        void upToAllowsNoneThroughMaximum() {
            SelectionCount count = SelectionCount.upTo(2);

            assertThat(count.allows(0)).isTrue();
            assertThat(count.allows(2)).isTrue();
            assertThat(count.allows(3)).isFalse();
        }

        @Test
        @DisplayName("Exactly a number allows only that number")
        void exactlyAllowsOnlyThatNumber() {
            SelectionCount count = SelectionCount.exactly(2);

            assertThat(count.allows(1)).isFalse();
            assertThat(count.allows(2)).isTrue();
            assertThat(count.allows(0)).isFalse();
        }

        @Test
        @DisplayName("Exactly a number or none also allows declining with none")
        void exactlyOrNoneAllowsNone() {
            SelectionCount count = SelectionCount.exactlyOrNone(2);

            assertThat(count.allows(0)).isTrue();
            assertThat(count.allows(1)).isFalse();
            assertThat(count.allows(2)).isTrue();
        }

        @Test
        @DisplayName("At least a minimum allows the minimum through the maximum")
        void atLeastAllowsMinimumThroughMaximum() {
            SelectionCount count = SelectionCount.atLeast(1, 3);

            assertThat(count.allows(0)).isFalse();
            assertThat(count.allows(1)).isTrue();
            assertThat(count.allows(3)).isTrue();
            assertThat(count.allows(4)).isFalse();
        }

        @Test
        @DisplayName("A maximum below the minimum is refused")
        void maximumBelowMinimumIsRefused() {
            assertThatThrownBy(() -> new SelectionCount(2, 1, false))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Why it refuses an answer")
    class Refusal {

        @Test
        @DisplayName("Too few names the exact number required")
        void tooFewNamesExactNumber() {
            assertThat(SelectionCount.exactly(2).refusal(1)).isEqualTo("Must select exactly 2 permanents");
        }

        @Test
        @DisplayName("Too many names the maximum")
        void tooManyNamesMaximum() {
            assertThat(SelectionCount.exactly(2).refusal(3)).isEqualTo("Too many permanents selected: 3 > 2");
        }

        @Test
        @DisplayName("A count that may be declined says so")
        void declinableCountSaysSo() {
            assertThat(SelectionCount.exactlyOrNone(1).refusal(2)).isEqualTo("Too many permanents selected: 2 > 1");
            assertThat(SelectionCount.atLeast(2, 3).refusal(1)).isEqualTo("Must select at least 2 permanents");
            assertThat(new SelectionCount(2, 2, true).refusal(1)).isEqualTo("Must select exactly 2 permanents or none");
        }

        @Test
        @DisplayName("A choice of cards names cards")
        void choiceOfCardsNamesCards() {
            assertThat(SelectionCount.exactly(1).refusal(0, "card")).isEqualTo("Must select exactly 1 card");
            assertThat(SelectionCount.exactly(1).refusal(2, "card")).isEqualTo("Too many cards selected: 2 > 1");
        }
    }

    @Nested
    @DisplayName("The legal answers a multi-permanent choice offers the AI")
    class LegalOptions {

        @Test
        @DisplayName("An exact tap offers only answers of the required size")
        void exactTapOffersOnlyRequiredSize() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    new MultiPermanentChoiceContext.TapPermanentsForAmount("Source", 2), "Tap two");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 2, 2));
        }

        @Test
        @DisplayName("An untap of up to a number still offers answering with none")
        void upToUntapOffersNone() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    new MultiPermanentChoiceContext.UntapPermanentsForAmount("Source", 2, true), "Untap up to two");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 0, 2));
        }

        @Test
        @DisplayName("An exact untap offers only answers of the required size")
        void exactUntapOffersOnlyRequiredSize() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 1,
                    new MultiPermanentChoiceContext.UntapPermanentsForAmount("Source", 1), "Untap one");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 1, 1));
        }

        @Test
        @DisplayName("A choice of exactly one among several offers only single picks")
        void exactlyOneAmongSeveralOffersOnlySinglePicks() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 3,
                    new MultiPermanentChoiceContext.DealDamageToDamagedPlayerControls(null, 2), "Choose one");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 1, 1));
        }

        @Test
        @DisplayName("Tapping other creatures for unblockability offers only the required number")
        void exactlyOrNoneOffersOnlyTheRequiredNumber() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 3,
                    new MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable(UUID.randomUUID(), 2), "Tap two");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 2, 2));
        }

        @Test
        @DisplayName("Returning chosen permanents offers at least the effect's minimum")
        void returnChosenOffersAtLeastTheMinimum() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 3,
                    new MultiPermanentChoiceContext.ReturnChosenPermanentsToHand(null, 2), "Return");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 2, 3));
        }

        @Test
        @DisplayName("A vote among objects offers one candidate, and also none when the vote allows casting no vote")
        void objectVoteOffersOneCandidate() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID());
            var mustVote = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    vote(false), "Vote");
            var mayAbstain = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    vote(true), "Vote");

            assertThat(mustVote.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 1, 1));
            assertThat(mayAbstain.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 0, 2));
        }

        private MultiPermanentChoiceContext.ObjectVoteChoice vote(boolean upToOne) {
            return new MultiPermanentChoiceContext.ObjectVoteChoice(UUID.randomUUID(), List.of(), List.of(), "",
                    List.of(), false, upToOne, false, "Council's Judgment");
        }

        @Test
        @DisplayName("Cultural Exchange's second player's creatures are offered only as many as the first's")
        void culturalExchangeSecondSelectionMatchesTheFirst() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 3,
                    new MultiPermanentChoiceContext.CulturalExchange(null, UUID.randomUUID(), UUID.randomUUID(),
                            UUID.randomUUID(), List.of(UUID.randomUUID(), UUID.randomUUID()), false), "Exchange");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 2, 2));
        }

        @Test
        @DisplayName("Ordering permanents on top of their owners' libraries offers only every one of them")
        void orderingOnTopOffersEveryPermanent() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    new MultiPermanentChoiceContext.PutPermanentsOnTopOfOwnersLibraries(List.of(), List.of(),
                            "Source"), "Order");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 2, 2));
        }

        @Test
        @DisplayName("Divided damage that needs a target offers at least one, and any number may be none")
        void dividedDamageNeedsATargetUnlessAnyNumber() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID());
            var oneOrMore = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    new MultiPermanentChoiceContext.StackedDividedDamageTargets(UUID.randomUUID(), null,
                            UUID.randomUUID(), 3, false, null, false), "Targets");
            var anyNumber = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 2,
                    new MultiPermanentChoiceContext.StackedDividedDamageTargets(UUID.randomUUID(), null,
                            UUID.randomUUID(), 3, false, null, true), "Targets");

            assertThat(oneOrMore.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 1, 2));
            assertThat(anyNumber.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 0, 2));
        }

        @Test
        @DisplayName("An additional cost's objects are offered at least its minimum")
        void additionalCostOffersAtLeastTheMinimum() {
            List<UUID> offered = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var choice = new PendingInteraction.MultiPermanentChoice(UUID.randomUUID(), offered, 3,
                    new MultiPermanentChoiceContext.CastStepCosts(null, null, 2), "Pay");

            assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiPermanentPick(offered, 2, 3));
        }
    }
}
