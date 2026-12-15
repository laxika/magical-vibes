package com.github.laxika.magicalvibes.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * What produced a unit of mana: the source's {@link ManaSourceTrait traits} and, for mana that a
 * source-specific spell-cast trigger watches ("whenever you cast a spell, if mana from this was spent"),
 * the id of the permanent that produced it. A unit may carry several traits at once, such as mana from a
 * snow artifact land.
 *
 * @param traits                   what the producing source was; never {@code null}
 * @param spellCastTriggerSourceId the producing permanent when a spell-cast trigger watches its mana,
 *                                 otherwise {@code null}
 */
public record ManaProvenance(Set<ManaSourceTrait> traits, UUID spellCastTriggerSourceId) {

    /** Mana with nothing recorded about its source. */
    public static final ManaProvenance NONE = new ManaProvenance(Set.of(), null);

    public ManaProvenance {
        Objects.requireNonNull(traits, "traits");
        traits = traits.isEmpty()
                ? Set.of()
                : Collections.unmodifiableSet(EnumSet.copyOf(traits));
    }

    /** Provenance carrying exactly {@code traits}. */
    public static ManaProvenance of(ManaSourceTrait... traits) {
        if (traits.length == 0) {
            return NONE;
        }
        EnumSet<ManaSourceTrait> set = EnumSet.noneOf(ManaSourceTrait.class);
        Collections.addAll(set, traits);
        return new ManaProvenance(set, null);
    }

    /** Whether the producing source had {@code trait}. */
    public boolean has(ManaSourceTrait trait) {
        return traits.contains(trait);
    }

    /** Whether nothing is recorded about the source. */
    public boolean isNone() {
        return traits.isEmpty() && spellCastTriggerSourceId == null;
    }

    /** This provenance with {@code trait} added. */
    public ManaProvenance with(ManaSourceTrait trait) {
        if (has(trait)) {
            return this;
        }
        EnumSet<ManaSourceTrait> set = EnumSet.of(trait);
        set.addAll(traits);
        return new ManaProvenance(set, spellCastTriggerSourceId);
    }

    /** This provenance, adding {@code trait} only when {@code condition} holds. */
    public ManaProvenance withIf(boolean condition, ManaSourceTrait trait) {
        return condition ? with(trait) : this;
    }

    /** This provenance recording {@code sourceId} as the permanent a spell-cast trigger watches. */
    public ManaProvenance withSpellCastTriggerSource(UUID sourceId) {
        return new ManaProvenance(traits, sourceId);
    }
}
