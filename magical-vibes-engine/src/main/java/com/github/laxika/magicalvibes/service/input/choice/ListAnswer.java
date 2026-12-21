package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.PendingInteraction;

/**
 * An answer to a list choice: the chosen option's {@code key}, its {@code index} among the prompt's keys ({@code -1}
 * for a typed card name the prompt didn't list) and the {@code choice} that was answered.
 */
public record ListAnswer(String key, int index, PendingInteraction.ColorChoice choice) {

    /** The answer {@code key} to {@code choice}. */
    public static ListAnswer of(PendingInteraction.ColorChoice choice, String key) {
        return new ListAnswer(key, choice.keys().indexOf(key), choice);
    }
}
