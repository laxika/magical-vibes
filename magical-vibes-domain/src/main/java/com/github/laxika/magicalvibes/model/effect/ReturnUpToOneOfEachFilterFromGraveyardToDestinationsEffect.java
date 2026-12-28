package com.github.laxika.magicalvibes.model.effect;

import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Collections;
import java.util.List;

/**
 * Returns up to one target card matching each filter from the controller's graveyard, with one
 * destination per target group.
 *
 * <p>{@code entersAnimatedAs}, when non-null, makes every card returned to the battlefield enter as
 * that animation ("They are 5/5 Elemental creatures in addition to their other types", Relive the
 * Past), so enter triggers already see creatures. It is only applied when every destination is the
 * battlefield or {@code enterTapped} is set, i.e. when the cards enter simultaneously.</p>
 */
public record ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect(
        List<CardPredicate> targetFilters,
        List<GraveyardChoiceDestination> destinations,
        List<Integer> minimumTargetCounts,
        boolean requiresDistinctTargets,
        boolean enterTapped,
        AnimatePermanentsEffect entersAnimatedAs
) implements IndependentlyTargetedGraveyardCardsEffect {

    public ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect(
            List<CardPredicate> targetFilters,
            List<GraveyardChoiceDestination> destinations,
            List<Integer> minimumTargetCounts,
            boolean requiresDistinctTargets,
            boolean enterTapped) {
        this(targetFilters, destinations, minimumTargetCounts, requiresDistinctTargets,
                enterTapped, null);
    }

    /** Every returned card enters as the given animation. */
    public ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect(
            List<CardPredicate> targetFilters,
            List<GraveyardChoiceDestination> destinations,
            AnimatePermanentsEffect entersAnimatedAs) {
        this(targetFilters, destinations,
                targetFilters == null ? List.of() : Collections.nCopies(targetFilters.size(), 0), false, false,
                entersAnimatedAs);
    }

    public ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect(
            List<CardPredicate> targetFilters,
            List<GraveyardChoiceDestination> destinations) {
        this(targetFilters, destinations,
                targetFilters == null ? List.of() : Collections.nCopies(targetFilters.size(), 0), false, false);
    }

    public ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect(
            List<CardPredicate> targetFilters,
            List<GraveyardChoiceDestination> destinations,
            List<Integer> minimumTargetCounts,
            boolean requiresDistinctTargets) {
        this(targetFilters, destinations, minimumTargetCounts, requiresDistinctTargets, false);
    }

    public ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect {
        if (targetFilters == null || targetFilters.isEmpty()
                || destinations == null
                || minimumTargetCounts == null
                || targetFilters.size() != destinations.size()
                || targetFilters.size() != minimumTargetCounts.size()) {
            throw new IllegalArgumentException("Target filters, destinations and minimum counts must have equal non-zero sizes");
        }
        if (minimumTargetCounts.stream().anyMatch(count -> count < 0 || count > 1)) {
            throw new IllegalArgumentException("Minimum target counts must be zero or one");
        }
        targetFilters = List.copyOf(targetFilters);
        destinations = List.copyOf(destinations);
        minimumTargetCounts = List.copyOf(minimumTargetCounts);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        List<CardSubject.TargetGraveyardCards> groups = new ArrayList<>(targetFilters.size());
        for (int group = 0; group < targetFilters.size(); group++) {
            CardSubject.TargetGraveyardCards targets = CardSubject.TargetGraveyardCards.upTo(targetFilters.get(group),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new Fixed(1))
                    .atLeast(new Fixed(minimumTargetCounts.get(group)));
            groups.add(requiresDistinctTargets ? targets.otherThanEarlierTargets() : targets);
        }
        return List.copyOf(groups);
    }

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.graveyardCard(GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
    }
}
