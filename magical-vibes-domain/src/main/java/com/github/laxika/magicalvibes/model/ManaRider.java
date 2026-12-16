package com.github.laxika.magicalvibes.model;

import java.util.Objects;

/**
 * An additional effect a unit of mana carries for the spell or ability it is spent on, or a delayed "when this
 * mana is spent" trigger (CR 106.6). It doesn't change the mana's type; the pool keeps it on the unit when the unit
 * moves or changes color. Each spent unit carrying a rider makes its own effect or delayed trigger (CR 106.6a).
 * Whether a rider fires for what the mana pays for is decided by the engine.
 */
public sealed interface ManaRider {

    /**
     * "If that mana is spent on a creature spell, it gains haste": until end of turn (Generator Servant), or with
     * no duration (Hall of the Bandit Lord).
     *
     * @param creatureSubtype when not {@code null}, only a creature spell with this subtype gains haste (Carnelian
     *                        Orb of Dragonkind)
     * @param untilEndOfTurn  whether the creature has haste only until end of turn
     */
    record Haste(CardSubtype creatureSubtype, boolean untilEndOfTurn) implements ManaRider {
    }

    /**
     * "That spell can't be countered".
     *
     * @param instantOrSorceryOnly whether only an instant or sorcery spell the mana is spent on gains it (Boseiju,
     *                             Who Shelters All); otherwise any spell does, the mana's restriction narrowing which
     *                             spells it can pay for (Cavern of Souls, Delighted Halfling)
     */
    record CantBeCountered(boolean instantOrSorceryOnly) implements ManaRider {
    }

    /**
     * "If that mana is spent on a [creature] spell, it enters with an additional +1/+1 counter on it".
     *
     * @param spells which creature spells gain the counter
     */
    record AdditionalCounter(CounterSpells spells) implements ManaRider {

        public AdditionalCounter {
            Objects.requireNonNull(spells, "spells");
        }
    }

    /** Which creature spells an {@link AdditionalCounter} rider gives a counter to. */
    enum CounterSpells {
        /** Any creature spell (Biophagus). */
        CREATURE,
        /** A non-Human creature spell (Animal Attendant). */
        NON_HUMAN_CREATURE,
        /** A multicolored creature spell (Guildmages' Forum). */
        MULTICOLORED_CREATURE
    }

    /**
     * "If that mana is spent to cast your commander, it enters with an additional +1/+1 counter for each time it was
     * cast from the command zone" (Opal Palace).
     */
    record CommanderCounters() implements ManaRider {
    }

    /** "If that mana is spent on a creature spell, it gains riot" (Domri, Chaos Bringer). */
    record Riot() implements ManaRider {
    }

    /**
     * "When this mana is spent to cast [a matching spell] or activate an ability, copy that spell or ability"
     * (Sunken Palace, Primal Wellspring, Pyromancer's Goggles).
     *
     * @param kind which spells or abilities the copy trigger fires for
     */
    record Copy(ManaCopyRider kind) implements ManaRider {

        public Copy {
            Objects.requireNonNull(kind, "kind");
        }
    }
}
