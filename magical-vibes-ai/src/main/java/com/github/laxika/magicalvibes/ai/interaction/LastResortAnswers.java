package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * What an AI answers a prompt with once the engine refused the answer of its strategy: plain answers of the prompt's own
 * {@link PendingInteraction#legalOptions()}, tried in turn until the engine takes one, since a restriction between the
 * things chosen together isn't among those options. Those that decline or choose the least come first. They make no
 * good play, but a game nobody answers stands still.
 */
public final class LastResortAnswers {

    /** More than any prompt needs; each costs one refusal. */
    private static final int MOST = 100;

    private LastResortAnswers() {
    }

    public static List<InteractionAnswer> of(PendingInteraction asked) {
        Stream<InteractionAnswer> answers = switch (asked) {
            case PendingInteraction.ColorChoice choice -> choice.keys().stream()
                    .filter(key -> !choice.disabledOptions().contains(key)).map(InteractionAnswer.ListOptionChosen::new);
            case PendingInteraction.Scry scry when scry.cards() != null ->
                    Stream.of(new InteractionAnswer.ScryOrder(inOrder(scry.cards().size()), List.of()));
            case PendingInteraction.LibraryReorder reorder when reorder.cards() != null ->
                    Stream.of(new InteractionAnswer.CardOrder(inOrder(reorder.cards().size())));
            case PendingInteraction.LookedAtCardsDistribution looked ->
                    Stream.of(new InteractionAnswer.CardDistribution(inOrder(looked.cards().size())));
            // All of it to one of them.
            case PendingInteraction.CombatDamageAssignment damage -> damage.validTargets().stream()
                    .map(target -> new InteractionAnswer.CombatDamageAssigned(damage.attackerIndex(),
                            Map.of(target.id(), damage.totalDamage())));
            default -> of(asked.legalOptions());
        };
        return answers.limit(MOST).toList();
    }

    private static Stream<InteractionAnswer> of(InteractionOptions options) {
        return switch (options) {
            case InteractionOptions.CardIndexPick pick ->
                    indices(pick.declinable(), pick.validIndices(), InteractionAnswer.CardIndexChosen::new);
            case InteractionOptions.GraveyardIndexPick pick ->
                    indices(pick.declinable(), pick.validIndices(), InteractionAnswer.GraveyardCardChosen::new);
            case InteractionOptions.LibraryIndexPick pick ->
                    indices(pick.declinable(), inOrder(pick.cardCount()), InteractionAnswer.LibraryCardChosen::new);
            case InteractionOptions.PermanentPick pick ->
                    pick.validIds().stream().map(InteractionAnswer.PermanentChosen::new);
            case InteractionOptions.MultiCardPick pick -> selections(orEmpty(pick.validCardIds()), pick.minCount(),
                    pick.maxCount()).map(InteractionAnswer.CardsChosen::new);
            case InteractionOptions.MultiPermanentPick pick -> selections(
                    Stream.of(orEmpty(pick.validIds()), orEmpty(pick.validPlayerIds()), orEmpty(pick.validCardIds()))
                            .flatMap(List::stream).toList(),
                    pick.minCount(), pick.maxCount()).map(InteractionAnswer.PermanentsChosen::new);
            case InteractionOptions.ListPick pick -> pick.options().stream().map(InteractionAnswer.ListChoiceMade::new);
            case InteractionOptions.AcceptDecline ignored ->
                    Stream.of(false, true).map(InteractionAnswer.MayAbilityChosen::new);
            case InteractionOptions.NumberPick pick ->
                    IntStream.rangeClosed(pick.min(), pick.max()).mapToObj(InteractionAnswer.NumberChosen::new);
            case InteractionOptions.Unenumerated ignored -> Stream.empty();
            case null -> Stream.empty();
        };
    }

    private static Stream<InteractionAnswer> indices(boolean declinable, List<Integer> valid,
                                                     IntFunction<InteractionAnswer> answer) {
        return Stream.concat(declinable ? Stream.of(-1) : Stream.empty(), orEmpty(valid).stream()).map(answer::apply);
    }

    /** Selections of {@code least} to {@code most} of {@code ids}, the smallest first: every run of neighbours. */
    private static Stream<List<UUID>> selections(List<UUID> ids, int least, int most) {
        return IntStream.rangeClosed(Math.max(0, least), Math.min(most, ids.size())).boxed().flatMap(size -> size == 0
                ? Stream.of(List.<UUID>of())
                : IntStream.rangeClosed(0, ids.size() - size).mapToObj(from -> List.copyOf(ids.subList(from, from + size))));
    }

    private static List<Integer> inOrder(int count) {
        return IntStream.range(0, count).boxed().toList();
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
