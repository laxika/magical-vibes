package com.github.laxika.magicalvibes.service.replacement;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawInstructionEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementEvent;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOptionPreview;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Applies the replacement and prevention effects that modify an event in the order CR 616.1
 * requires. While two or more apply, the event's chooser picks the next one through a
 * {@link ChoiceContext.ReplacementEffectOrder} prompt; after each application the applicable set
 * is collected again (CR 616.1f), excluding every effect already applied (CR 614.5).
 * Self-replacement effects go first (CR 616.1a).
 *
 * <p>No prompt is shown when a single effect applies, or when every applicable effect is
 * {@linkplain ReplacementOption#pure() pure} and every possible order — including effects that
 * only become applicable along the way (CR 616.2) — ends in the same event. Those effects are then
 * applied in collection order, because no choice could change anything.
 *
 * <p>Each prompt option is a {@link ChoiceOption} keyed by its effect's {@link ReplacementOption#key() key} and read as
 * its {@link GameText} label, rendered for whoever the prompt is sent to: a face-down source is named to the players
 * who may look at it and masked for everyone else (CR 708.5, 708.6), and labels that read the same to one player are
 * numbered apart for that player ({@link ChoiceOption#labelsFor}). The answer is the chosen key.
 *
 * <p>Collecting the applicable effects and previewing pure ones change nothing, so each runs inside one
 * {@linkplain GameQueryService#withQueryScope query scope}: every candidate source scans the battlefield
 * with layered queries, and a scope confirms the board once instead of once per query.
 */
@Service
public class ReplacementOrderService {

    static final String PROMPT = "Choose the replacement or prevention effect to apply next.";
    static final String DIVISION_PROMPT = "Choose which source's damage is prevented.";
    private static final String REDIRECTION_DIVISION_PROMPT = "Choose which source's damage is redirected.";
    private static final int MAX_PREVIEW_LEAVES = 720;

    private final List<ReplacementCandidateSource<?>> sources;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameQueryService gameQueryService;

    public ReplacementOrderService(@Lazy List<ReplacementCandidateSource<?>> sources,
                                   @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                                   @Lazy GameQueryService gameQueryService) {
        this.sources = sources;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.gameQueryService = gameQueryService;
    }

    /** What became of an event handed to {@link #run} or {@link #answer}. */
    public sealed interface Outcome<E extends ReplacementEvent> {

        /** Every applicable effect has been applied; {@code event} is what actually happens. */
        record Completed<E extends ReplacementEvent>(E event) implements Outcome<E> {}

        /** The chooser is being asked which effect to apply next. */
        record Prompted<E extends ReplacementEvent>() implements Outcome<E> {}

        /**
         * An applied effect is waiting for a decision of its own; {@code event}, with that effect
         * already applied, continues through {@link #run} afterwards.
         */
        record Suspended<E extends ReplacementEvent>(E event) implements Outcome<E> {}
    }

    private record Candidate<E extends ReplacementEvent>(ReplacementCandidateSource<E> source,
                                                         ReplacementOption option) {}

    /** Applies every effect that modifies {@code event}, prompting whenever the order matters. */
    public <E extends ReplacementEvent> Outcome<E> run(GameData gameData, E event) {
        E current = event;
        while (true) {
            List<Candidate<E>> candidates = applicable(gameData, current);
            if (candidates.isEmpty()) {
                return new Outcome.Completed<>(current);
            }
            if (candidates.size() > 1 && (isDivision(candidates) || !orderIsIrrelevant(gameData, current, candidates))) {
                prompt(gameData, current, candidates);
                return new Outcome.Prompted<>();
            }
            switch (applyCandidate(gameData, current, candidates.getFirst())) {
                case ReplacementCandidateSource.ApplyResult.Applied<E> applied -> current = applied.event();
                case ReplacementCandidateSource.ApplyResult.Suspended<E> suspended -> {
                    return new Outcome.Suspended<>(suspended.event());
                }
            }
        }
    }

    /**
     * Applies the effect the chooser picked from {@code order}, then continues the event. The pick is the chosen
     * option's {@link ReplacementOption#key() key}, never its label: a label reads differently to different players. An
     * effect that stopped applying since it was offered isn't applied; the event goes on with those that still do
     * (CR 616.1f).
     */
    @SuppressWarnings("unchecked")
    public <E extends ReplacementEvent> Outcome<E> answer(GameData gameData,
                                                          ChoiceContext.ReplacementEffectOrder order,
                                                          String key) {
        E event = (E) order.event();
        if (order.options().stream().noneMatch(option -> option.key().equals(key))) {
            throw new IllegalArgumentException("Invalid replacement effect: " + key);
        }
        Candidate<E> chosen = applicable(gameData, event).stream()
                .filter(candidate -> candidate.option().key().equals(key))
                .findFirst().orElse(null);
        if (chosen == null) {
            return run(gameData, event);
        }
        return switch (applyCandidate(gameData, event, chosen)) {
            case ReplacementCandidateSource.ApplyResult.Applied<E> applied -> run(gameData, applied.event());
            case ReplacementCandidateSource.ApplyResult.Suspended<E> suspended ->
                    new Outcome.Suspended<>(suspended.event());
        };
    }

    /**
     * Every distinct final event {@code event} could become depending on the chooser's decisions,
     * computed without changing the game. Effects that are not pure count as applied without
     * modifying the event. The returned events carry no applied keys.
     */
    public <E extends ReplacementEvent> Set<E> possibleOutcomes(GameData gameData, E event) {
        return possibleOutcomesWithEffects(gameData, event).keySet();
    }

    /** As {@link #possibleOutcomes}, each with the effects that lead to it, in the first order found that does. */
    public <E extends ReplacementEvent> Map<E, List<ReplacementOption>> possibleOutcomesWithEffects(GameData gameData,
                                                                                                    E event) {
        return gameQueryService.withQueryScope(gameData, () -> {
            Map<E, List<ReplacementOption>> outcomes = new LinkedHashMap<>();
            collectOutcomes(gameData, event, List.of(), outcomes, new int[]{0});
            return outcomes;
        });
    }

    private <E extends ReplacementEvent> void collectOutcomes(GameData gameData, E event,
                                                              List<ReplacementOption> applied,
                                                              Map<E, List<ReplacementOption>> outcomes,
                                                              int[] leaves) {
        if (leaves[0] >= MAX_PREVIEW_LEAVES) {
            return;
        }
        List<Candidate<E>> candidates = applicable(gameData, event);
        if (candidates.isEmpty()) {
            leaves[0]++;
            outcomes.putIfAbsent(withoutAppliedKeys(event), applied);
            return;
        }
        for (Candidate<E> candidate : candidates) {
            List<ReplacementOption> next = new ArrayList<>(applied);
            next.add(candidate.option());
            collectOutcomes(gameData, preview(gameData, event, candidate), next, outcomes, leaves);
        }
    }

    /** Whether the candidates are the ways to divide a prevention or redirection among several sources' damage (CR 615.7). */
    private static <E extends ReplacementEvent> boolean isDivision(List<Candidate<E>> candidates) {
        return candidates.getFirst().option().kind() == ReplacementOption.Kind.DIVISION;
    }

    private <E extends ReplacementEvent> boolean orderIsIrrelevant(GameData gameData, E event,
                                                                   List<Candidate<E>> candidates) {
        return gameQueryService.withQueryScope(gameData, () -> allPure(gameData, event, candidates, new int[]{0})
                && possibleOutcomes(gameData, event).size() == 1);
    }

    private <E extends ReplacementEvent> boolean allPure(GameData gameData, E event,
                                                         List<Candidate<E>> candidates, int[] visited) {
        for (Candidate<E> candidate : candidates) {
            if (!candidate.option().pure() || ++visited[0] > MAX_PREVIEW_LEAVES) {
                return false;
            }
            E next = preview(gameData, event, candidate);
            if (!allPure(gameData, next, applicable(gameData, next), visited)) {
                return false;
            }
        }
        return true;
    }

    /** The effects that would modify {@code event} as it stands now. Changes nothing. */
    public <E extends ReplacementEvent> List<ReplacementOption> options(GameData gameData, E event) {
        return applicable(gameData, event).stream().map(Candidate::option).toList();
    }

    private <E extends ReplacementEvent> List<Candidate<E>> applicable(GameData gameData, E event) {
        return gameQueryService.withQueryScope(gameData, () -> collectApplicable(gameData, event));
    }

    private <E extends ReplacementEvent> List<Candidate<E>> collectApplicable(GameData gameData, E event) {
        List<Candidate<E>> candidates = new ArrayList<>();
        for (ReplacementCandidateSource<?> source : sources) {
            if (!source.eventType().isInstance(event)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            ReplacementCandidateSource<E> typed = (ReplacementCandidateSource<E>) source;
            for (ReplacementOption option : typed.applicable(gameData, event)) {
                if (!event.appliedKeys().contains(option.key())) {
                    candidates.add(new Candidate<>(typed, option));
                }
            }
        }
        if (candidates.stream().anyMatch(c -> c.option().kind() == ReplacementOption.Kind.SELF_REPLACEMENT)) {
            candidates.removeIf(c -> c.option().kind() != ReplacementOption.Kind.SELF_REPLACEMENT);
        }
        return candidates;
    }

    @SuppressWarnings("unchecked")
    private <E extends ReplacementEvent> ReplacementCandidateSource.ApplyResult<E> applyCandidate(
            GameData gameData, E event, Candidate<E> candidate) {
        String key = candidate.option().key();
        // The effect is spent from the moment it applies (CR 614.5), so damage it redirects carries it.
        return switch (candidate.source().apply(gameData, (E) event.withApplied(key), candidate.option())) {
            case ReplacementCandidateSource.ApplyResult.Applied<E> applied ->
                    new ReplacementCandidateSource.ApplyResult.Applied<>((E) applied.event().withApplied(key));
            case ReplacementCandidateSource.ApplyResult.Suspended<E> suspended ->
                    new ReplacementCandidateSource.ApplyResult.Suspended<>((E) suspended.event().withApplied(key));
        };
    }

    @SuppressWarnings("unchecked")
    private <E extends ReplacementEvent> E preview(GameData gameData, E event, Candidate<E> candidate) {
        E modified = candidate.option().pure()
                ? gameQueryService.withQueryScope(gameData,
                        () -> candidate.source().transform(gameData, event, candidate.option()))
                : event;
        return (E) modified.withApplied(candidate.option().key());
    }

    @SuppressWarnings("unchecked")
    private static <E extends ReplacementEvent> E withoutAppliedKeys(E event) {
        return (E) event.withoutAppliedKeys();
    }

    /**
     * The player who orders the effects (CR 616.1): the event's chooser, but for a token creation the player the tokens
     * would be created under once Crafty Cutpurse changed it, whose replacements are the ones that apply (the Crafty
     * Cutpurse ruling: "the token's would-be controller chooses").
     */
    private UUID chooser(GameData gameData, ReplacementEvent event) {
        if (event instanceof TokenCreationEvent tokens) {
            UUID wouldBeController = gameQueryService.resolveTokenCreationController(
                    gameData, tokens.controllerId(), false);
            return wouldBeController != null ? wouldBeController : event.chooserId();
        }
        return event.chooserId();
    }

    /**
     * Asks which of {@code candidates} applies next, after a prompt already open. An event of a mana ability activated
     * during a payment prompt asks in front of that prompt (CR 605.3a).
     */
    private <E extends ReplacementEvent> void prompt(GameData gameData, E event, List<Candidate<E>> candidates) {
        List<ReplacementOption> options = candidates.stream().map(Candidate::option).toList();
        boolean division = isDivision(candidates);
        List<ReplacementOptionPreview> previews = new ArrayList<>();
        // What a draw becomes can't be told by an amount.
        List<Candidate<E>> previewed = event instanceof DrawEvent || event instanceof DrawInstructionEvent
                ? List.of() : candidates;
        for (Candidate<E> candidate : previewed) {
            if (division) {
                // However it is divided, the same amount is prevented or redirected.
                int left = event.amount() - ((DamageEvent) event).undivided().amount();
                previews.add(new ReplacementOptionPreview(candidate.option().key(), left, left));
                continue;
            }
            Set<E> outcomes = possibleOutcomes(gameData, preview(gameData, event, candidate));
            previews.add(new ReplacementOptionPreview(candidate.option().key(),
                    outcomes.stream().mapToInt(ReplacementEvent::amount).min().orElse(event.amount()),
                    outcomes.stream().mapToInt(ReplacementEvent::amount).max().orElse(event.amount())));
        }
        PendingInteraction.ColorChoice choice = new PendingInteraction.ColorChoice(
                chooser(gameData, event), null, null, new ChoiceContext.ReplacementEffectOrder(event, options, previews),
                options.stream().map(option -> new ChoiceOption(option.key(), option.label())).toList(),
                GameText.plain(!division ? PROMPT : ((DamageEvent) event).undivided().isRedirected()
                        ? REDIRECTION_DIVISION_PROMPT : DIVISION_PROMPT));
        if (gameData.interaction.isAwaitingInput() && !gameData.interaction.nestsNewPrompt()) {
            gameData.queueInteraction(choice);
        } else {
            interactionHandlerRegistry.begin(gameData, choice);
        }
    }
}
