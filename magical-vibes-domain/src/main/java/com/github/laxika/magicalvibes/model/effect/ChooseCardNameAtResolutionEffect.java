package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;

import java.util.List;
import java.util.Objects;

/**
 * "Choose a [nonland] card name": the controller, or the player {@code chooser} names, chooses it as the effect
 * resolves. A {@code StepKind.NAME} step, who chose which name: the steps after it read it with
 * {@code CardHasNameChosenThisResolutionPredicate}. A name chosen with no {@code chooser} given is also kept by a source
 * permanent as its chosen name. "Each player chooses a card name" is {@code RepeatEffect.forEachPlayer(eachPlayer(),
 * choose.by(Subjects.triggeringPlayer()))}: after the loop the step holds every player's name, and
 * {@code CardHasNameChosenThisResolutionPredicate.byItsOwner()} compares a card with its own player's (Conundrum
 * Sphinx).
 *
 * @param requiredType      the type a card of the name must have, or {@code null}
 * @param excludedTypes     types whose names can't be chosen ("a nonland card name")
 * @param notBasicLandName  "a card name other than a basic land card name"
 * @param chooser           who chooses: {@code null} for the controller; never a target
 */
public record ChooseCardNameAtResolutionEffect(CardType requiredType, List<CardType> excludedTypes,
                                               boolean notBasicLandName, PlayerSubject chooser) implements CardEffect {

    public ChooseCardNameAtResolutionEffect {
        excludedTypes = List.copyOf(excludedTypes);
        if (chooser != null && chooser.declaresTarget()) {
            throw new IllegalArgumentException("A card name's chooser is no target: " + chooser);
        }
    }

    public ChooseCardNameAtResolutionEffect(CardType requiredType, List<CardType> excludedTypes,
                                            boolean notBasicLandName) {
        this(requiredType, excludedTypes, notBasicLandName, null);
    }

    public ChooseCardNameAtResolutionEffect(CardType requiredType) {
        this(requiredType, List.of(), false);
    }

    public ChooseCardNameAtResolutionEffect() {
        this(null);
    }

    /** "Choose a nonland card name". */
    public static ChooseCardNameAtResolutionEffect excluding(CardType type) {
        return new ChooseCardNameAtResolutionEffect(null, List.of(type), false);
    }

    /** "Choose a card name other than a basic land card name". */
    public static ChooseCardNameAtResolutionEffect otherThanABasicLand() {
        return new ChooseCardNameAtResolutionEffect(null, List.of(), true);
    }

    /** "[chooser] chooses a card name": "that player" of a run for each player is {@code Subjects.triggeringPlayer()}. */
    public ChooseCardNameAtResolutionEffect by(PlayerSubject chooser) {
        return new ChooseCardNameAtResolutionEffect(requiredType, excludedTypes, notBasicLandName,
                Objects.requireNonNull(chooser, "chooser"));
    }
}
