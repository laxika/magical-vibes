package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Makes creatures in the selected subject every creature type, without granting them changeling or any other ability.
 * As a static effect, the own-creatures mode also applies to that controller's creature spells and creature cards
 * they own outside the battlefield; the self mode applies to the source card in every zone. The optional filter
 * narrows the affected battlefield permanents.
 *
 * <p>Made by a resolving spell or ability ("target creature becomes every creature type until end of turn", "up to
 * one target creature gains all creature types"), it applies to the permanents the subject names as it resolves for
 * {@code duration}: until end of turn by default, or with no end ({@link #permanently()}: "This effect doesn't end",
 * CR 611.2a). A static ability ignores {@code duration}; it applies as long as the ability does.
 *
 * @param subject  the creatures made every creature type
 * @param filter   narrows the affected battlefield permanents, or {@code null}
 * @param duration how long a resolving spell's or ability's grant lasts
 */
public record GrantAllCreatureTypesToOwnCreaturesEffect(PermanentSubject subject, PermanentPredicate filter,
                                                        Duration duration)
        implements CardEffect {

    public GrantAllCreatureTypesToOwnCreaturesEffect {
        Objects.requireNonNull(duration, "duration");
    }

    public GrantAllCreatureTypesToOwnCreaturesEffect(PermanentSubject subject, PermanentPredicate filter) {
        this(subject, filter, Duration.UNTIL_END_OF_TURN);
    }

    public GrantAllCreatureTypesToOwnCreaturesEffect() {
        this(Subjects.otherCreaturesYouControl(), null);
    }

    public GrantAllCreatureTypesToOwnCreaturesEffect(PermanentSubject subject) {
        this(subject, null);
    }

    public static GrantAllCreatureTypesToOwnCreaturesEffect toSelf() {
        return new GrantAllCreatureTypesToOwnCreaturesEffect(Subjects.source(), null);
    }

    /** This grant made by a resolving spell or ability with no end ("This effect doesn't end.", CR 611.2a). */
    public GrantAllCreatureTypesToOwnCreaturesEffect permanently() {
        return new GrantAllCreatureTypesToOwnCreaturesEffect(subject, filter, Duration.PERMANENT);
    }

    @Override
    public TargetSpec targetSpec() {
        return subject instanceof PermanentSubject.Target
                ? TargetSpec.benign(TargetPredicates.creature())
                : TargetSpec.NONE;
    }
}
