package com.github.laxika.magicalvibes.model.effect;

/**
 * The CR 106.6 rider an {@link AwardAnyColorManaEffect} puts on the mana it produces — a restriction
 * on what the mana can be spent on, an additional effect on whatever it is spent on, or a delayed
 * triggered ability that fires when it is spent. None of these change the mana's type.
 *
 * <p>The constant usually fixes <em>how</em> the colour is chosen. {@link #FLASHBACK_ONLY},
 * {@link #EXILED_SPELL_ONLY}, and {@link #SUBTYPE_SPELL_OR_ABILITY} are the "add N mana in any
 * combination of colors" wordings, where the controller picks a colour per mana. A
 * {@link #SUBTYPE_SPELL} effect may also explicitly carry that wording, so the axis is carried
 * separately on the effect when needed.
 */
public enum ManaSpendRestriction {

    /** No rider — "Add N mana of any one color" lands in the ordinary pool (Birds of Paradise). */
    NONE,

    /** Choose a color in the activating player's commander's color identity (Command Tower). */
    COMMANDER_COLOR_IDENTITY,

    /** Choose a color in the commander's color identity; mana spent on the commander adds entry counters (Opal Palace). */
    COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS,

    /** Spendable only to cast the activating player's commander (Jeweled Lotus). */
    COMMANDER_ONLY,

    /** Spendable only to cast spells, not to pay activated ability costs (Leyline Immersion). */
    SPELL_ONLY,

    /** Spendable only to cast spells with devoid (Corrupted Crossroads). */
    DEVOID_SPELL,

    /** Spendable only to pay activated ability costs (Thran Turbine). */
    ABILITIES,

    /** Choose from the colors of the source permanent's imprinted card (Chrome Mox). */
    IMPRINTED_CARD_COLORS,

    /** Choose from the colors of cards exiled with the source permanent (Pit of Offerings). */
    EXILED_CARD_COLORS,
    /** Choose from the current colors of the source permanent (Katilda, Dawnhart Prime). */
    SOURCE_PERMANENT_COLORS,

    /** Choose from the colors of the cards in the activating player's graveyard (Corrupted Grafstone). */
    GRAVEYARD_CARD_COLORS,

    /** Choose from the colors previously chosen for the source permanent. */
    CHOSEN_COLORS,

    /** Spendable only to cast spells with the legendary supertype. */
    LEGENDARY_SPELLS,

    /** Spendable only to cast spells with the legendary supertype, and that spell can't be countered (Delighted Halfling). */
    LEGENDARY_SPELLS_UNCOUNTERABLE,

    /**
     * Unrestricted mana that also registers the delayed trigger copying the instant or sorcery it
     * pays for (Primal Wellspring).
     */
    INSTANT_SORCERY_COPY,

    /** Spendable only to cast instant and sorcery spells (Resonating Lute). */
    INSTANT_SORCERY_ONLY,

    /** Spendable only to cast instant, sorcery, or one of the effect's printed subtypes (Séance Board). */
    INSTANT_SORCERY_OR_SUBTYPES,

    /** Spendable only to cast artifact spells or activate abilities of artifacts (Vedalken Engineer). */
    ARTIFACT_SPELLS_OR_ABILITIES,

    /** Spendable only to cast spells with flashback from a graveyard (Altar of the Lost). */
    FLASHBACK_ONLY,

    /** Spendable only to cast spells from exile (Interdimensional Web Watch). */
    EXILED_SPELL_ONLY,
    /** Spendable only to cast spells from a graveyard (Rootcoil Creeper). */
    GRAVEYARD_SPELL_ONLY,

    /** Spendable only to cast spells that are not from the controller's starting deck. */
    OUTSIDE_STARTING_DECK_SPELL_ONLY,

    /** Spendable only to cast creature spells of any type (Ancient Ziggurat, Somberwald Sage). */
    CREATURE_SPELL_ONLY,
    CREATURE_OR_ENCHANTMENT_SPELL_ONLY,

    /** Spendable only to cast kicked spells (Elfhame Druid, Throne of Makindi). */
    KICKED_SPELLS,

    /** Spendable only to cast multicolored spells (Pillar of the Paruns). */
    MULTICOLORED_SPELLS,

    /** Spendable only to cast creature spells of the effect's printed subtype (The Seedcore). */
    SUBTYPE_CREATURE_SPELL,

    /** Spendable only to cast planeswalker spells (Interplanar Beacon). */
    PLANESWALKER_SPELLS,

    /** Spendable only to cast creature spells or activate abilities of creature sources (Gwenna, Eyes of Gaea). */
    CREATURE_SPELLS_OR_ABILITIES,

    /** Spendable only to activate abilities of creatures, with colors chosen from the source creature. */
    CREATURE_COLORS_ABILITIES,

    /** Spendable only to activate abilities of creature sources, with any colors allowed. */
    CREATURE_ABILITIES,

    /**
     * Spendable only to cast creature spells of the type chosen as the source entered
     * (Pillar of Origins, Unclaimed Territory).
     */
    CHOSEN_SUBTYPE_CREATURE,

    /** Spendable only to cast spells of the source permanent's chosen creature subtype. */
    CHOSEN_SUBTYPE_SPELL,

    /**
     * Spendable only to cast spells of the source permanent's chosen creature subtype or activate
     * abilities of permanents of that subtype.
     */
    CHOSEN_SUBTYPE_SPELL_OR_ABILITY,

    /** Spendable only to cast creature spells of the source's chosen subtype or activate abilities
     * of creature sources of that subtype (Secluded Courtyard). */
    CHOSEN_SUBTYPE_CREATURE_SOURCE_SPELL_OR_ABILITY,

    /**
     * As {@link #CHOSEN_SUBTYPE_CREATURE}, and the spell it pays for can't be countered
     * (Cavern of Souls).
     */
    CHOSEN_SUBTYPE_CREATURE_UNCOUNTERABLE,

    /**
     * Spendable only to cast spells of the effect's own {@code subtype} (Sliver Hive). Routes into
     * the same spell-only bucket as {@link #CHOSEN_SUBTYPE_CREATURE}, so it cannot pay for activated
     * abilities either; the difference is that the subtype is printed on the card rather than chosen
     * as the source entered.
     */
    SUBTYPE_SPELL,

    /**
     * Spendable only to cast spells of the effect's own {@code subtype} or to activate abilities of
     * permanents of that subtype (Smokebraider, Primal Beyond).
     */
    SUBTYPE_SPELL_OR_ABILITY,

    /** Spendable only to cast Mount or Vehicle spells (Intrepid Stablemaster). */
    MOUNT_OR_VEHICLE_SPELL,

    /** Spendable only to cast spells with mana value 4 or greater (Ashling, Rimebound). */
    MANA_VALUE_AT_LEAST_FOUR,

    CREATURE_SPELL_MANA_VALUE_AT_LEAST_FOUR_OR_X,

    /**
     * Spendable only to cast Cleric, Rogue, Warrior, or Wizard spells or activate abilities of those
     * subtypes (Base Camp).
     */
    PARTY_SPELL_OR_ABILITY;

    /**
     * Whether the mana's colour is one of the colours of the objects this names ({@link #IMPRINTED_CARD_COLORS},
     * {@link #EXILED_CARD_COLORS}, {@link #SOURCE_PERMANENT_COLORS}, {@link #GRAVEYARD_CARD_COLORS}). Nothing restricts
     * what that mana is spent on; with no such colour it is of an undefined type, so none is made (CR 106.5).
     */
    public boolean readsObjectColors() {
        return this == IMPRINTED_CARD_COLORS || this == EXILED_CARD_COLORS || this == SOURCE_PERMANENT_COLORS
                || this == GRAVEYARD_CARD_COLORS;
    }
}
