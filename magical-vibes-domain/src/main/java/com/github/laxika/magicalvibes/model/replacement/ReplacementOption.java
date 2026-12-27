package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Objects;

/**
 * One replacement or prevention effect that currently applies to a {@link ReplacementEvent}.
 *
 * @param key   identifies the effect instance (its family and source) for CR 614.5 bookkeeping; also what the
 *              chooser's answer is matched by, so it is unique among the effects that apply to one event
 * @param label what the choosing player reads for it, naming a face-down object only to the players who may look at
 *              it (CR 708.5, 708.6); never matched against an answer
 * @param kind  how the effect modifies the event
 * @param pure  {@code true} when applying it only changes the event itself — no shield consumed,
 *              no rider, no prompt — so it can be previewed without touching the game
 */
public record ReplacementOption(String key, GameText label, Kind kind, boolean pure) {

    public ReplacementOption {
        Objects.requireNonNull(key);
        Objects.requireNonNull(label);
    }

    /** An option whose label names no object. */
    public ReplacementOption(String key, String label, Kind kind, boolean pure) {
        this(key, GameText.plain(label), kind, pure);
    }

    /** CR 616.1a puts self-replacement effects ahead of every other kind. */
    public enum Kind {
        SELF_REPLACEMENT,
        REPLACEMENT,
        REDIRECT,
        PREVENTION,
        /** Not an effect: one way to divide what an effect prevents or redirects among several sources' damage (CR 615.7). */
        DIVISION
    }
}
