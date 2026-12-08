package com.github.laxika.magicalvibes.model.text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * One option of a list choice: the key its answer is matched by, and the text a player reads for it.
 *
 * <p>The {@code key} is stable and the same for every player: an id, an index or an enum name, never a rendered name.
 * The {@code label} is {@link GameText}, so an option that names a face-down object names it only to the players who
 * may look at it (CR 708.5, 708.6). An option whose label never names an object is {@link #plain(String)}: its text is
 * its key.
 *
 * <p>The client is sent each option's label as its reader reads it and answers with that string, so the prompt and the
 * answer go through the same two methods: {@link #labelsFor} renders the options for a player, numbering identical
 * renderings apart, and {@link #keyFor} maps a string that player was shown back to its option's key. Both must be
 * given the same reader, the player the prompt is sent to and whose connection answers.
 *
 * @param key   what the answer is matched by; never null
 * @param label what a player reads for the option; never null
 */
public record ChoiceOption(String key, GameText label) {

    public ChoiceOption {
        Objects.requireNonNull(key);
        Objects.requireNonNull(label);
    }

    /** An option that names no object: {@code text} is both its key and what every player reads. */
    public static ChoiceOption plain(String text) {
        return new ChoiceOption(text, GameText.plain(text));
    }

    /** {@link #plain(String)} for each of {@code texts}, in order. */
    public static List<ChoiceOption> plain(List<String> texts) {
        return texts.stream().map(ChoiceOption::plain).toList();
    }

    /** The keys of {@code options}, in order. */
    public static List<String> keys(List<ChoiceOption> options) {
        return options.stream().map(ChoiceOption::key).toList();
    }

    /** Whether every player reads this option as its key: plain text equal to the key. */
    public boolean readsAsKey() {
        return label.segments().stream().allMatch(GameText.Plain.class::isInstance)
                && label.renderPublic().equals(key);
    }

    /**
     * Each of {@code options} as {@code viewerId} reads it, in order. Labels that read the same to this player, such
     * as two face-down permanents to an opponent, are numbered by occurrence ("a face-down permanent (1)", "a face-down
     * permanent (2)"), so every string this player is shown names one option.
     */
    public static List<String> labelsFor(List<ChoiceOption> options, UUID viewerId) {
        List<String> rendered = options.stream().map(option -> option.label().renderFor(viewerId)).toList();
        Map<String, Integer> totals = new HashMap<>();
        rendered.forEach(text -> totals.merge(text, 1, Integer::sum));
        Map<String, Integer> seen = new HashMap<>();
        List<String> labels = new ArrayList<>(rendered.size());
        for (String text : rendered) {
            if (totals.get(text) == 1) {
                labels.add(text);
            } else {
                labels.add(text + " (" + seen.merge(text, 1, Integer::sum) + ")");
            }
        }
        return labels;
    }

    /**
     * The key {@code viewerId}'s answer {@code shownLabel} picks. When every option reads as its own distinct key, the
     * answer is the key already and is returned unchanged, for its handler to check (a card name may be typed, not
     * picked); otherwise it is mapped with {@link #keyFor}.
     *
     * @throws IllegalArgumentException when an option names an object and none reads as {@code shownLabel}
     */
    public static String keyForAnswer(List<ChoiceOption> options, UUID viewerId, String shownLabel) {
        boolean answeredByKey = options.stream().allMatch(ChoiceOption::readsAsKey)
                && options.stream().map(ChoiceOption::key).distinct().count() == options.size();
        return answeredByKey ? shownLabel : keyFor(options, viewerId, shownLabel);
    }

    /**
     * The key of the option {@code viewerId} was shown as {@code shownLabel} by {@link #labelsFor}.
     *
     * @throws IllegalArgumentException when no option reads as {@code shownLabel} to that player
     */
    public static String keyFor(List<ChoiceOption> options, UUID viewerId, String shownLabel) {
        int index = labelsFor(options, viewerId).indexOf(shownLabel);
        if (index < 0) {
            throw new IllegalArgumentException("Invalid choice: " + shownLabel);
        }
        return options.get(index).key();
    }
}
