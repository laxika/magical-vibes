package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GameData;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * What a library-to-battlefield effect does next with the permanents selected for it.
 *
 * <p>The follow-up is the card's own effect, written without the permanents: the choice handler records the permanents
 * put onto the battlefield as the picks of the entry the follow-up resolves in ({@code StackEntry.recordPicks}, and,
 * when there is one, as its chosen permanent), and the effect reads them from there.</p>
 */
public interface LibrarySelectionFollowUp {

    /** The follow-up's effect, which reads the selected permanents from the resolving entry's picks. */
    CardEffect effect();

    String prompt();

    /** Whether the follow-up is applicable to the selected permanents at this point in resolution. */
    default boolean shouldOffer(GameData gameData, List<UUID> selectedPermanentIds) {
        return true;
    }

    /** Whether the follow-up is offered as a separate reflexive may ability. */
    default boolean optional() {
        return true;
    }

    /**
     * "If it's an Equipment, you may attach it", "if it's a double-faced card, you may transform it": {@code effect} is
     * the next step of the resolution that put the permanents onto the battlefield (CR 608.2c), reading them as
     * {@code Subjects.picked(...)}; a "you may" in it is the effect's own {@code MayEffect}.
     */
    static LibrarySelectionFollowUp inResolution(CardEffect effect) {
        Objects.requireNonNull(effect, "effect");
        return new LibrarySelectionFollowUp() {
            @Override
            public CardEffect effect() {
                return effect;
            }

            @Override
            public String prompt() {
                return effect instanceof MayEffect may ? may.prompt() : "";
            }

            @Override
            public boolean optional() {
                return false;
            }
        };
    }

    /**
     * "When you put one or more Equipment onto the battlefield this way, you may attach one of them to a Samurai you
     * control": {@code effect} is a reflexive ability of its own (CR 603.12), put on the stack once any permanent was put
     * onto the battlefield, its "you may" ({@code prompt}) asked as it resolves; it reads the permanents as
     * {@code Subjects.picked(...)}.
     */
    static LibrarySelectionFollowUp reflexive(CardEffect effect, String prompt) {
        Objects.requireNonNull(effect, "effect");
        Objects.requireNonNull(prompt, "prompt");
        return new LibrarySelectionFollowUp() {
            @Override
            public CardEffect effect() {
                return effect;
            }

            @Override
            public String prompt() {
                return prompt;
            }
        };
    }
}
