package com.github.laxika.magicalvibes.model;

/**
 * A cross-target restriction that a multi-target spell/ability imposes on the whole set of
 * chosen targets at announcement time (CR 601.2c), in addition to the per-position target
 * filters. Enforced by the targeting services, not by an individual {@code TargetFilter}
 * (which only sees one target at a time).
 */
public enum MultiTargetConstraint {
    /** The chosen creatures must share no creature types (e.g. Rivals' Duel). */
    SHARE_NO_CREATURE_TYPES,
    /** The chosen creatures must share at least one creature type. */
    SHARE_CREATURE_TYPES,
    /** The chosen creatures must have equal effective toughness. */
    SHARE_TOUGHNESS,
    /**
     * The chosen permanents must share at least one of the card types artifact, creature, or land
     * (e.g. Gauntlets of Chaos: the opponent's permanent must share one of those types with your
     * artifact/creature/land).
     */
    SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE,
    /**
     * The chosen permanents must share at least one of the card types artifact or creature — land
     * alone does not satisfy it (e.g. Legerdemain: "target artifact or creature and another target
     * permanent that shares one of those types with it").
     */
    SHARE_ARTIFACT_OR_CREATURE_TYPE,
    /** The chosen permanents must share at least one card type (e.g. Daring Thief). */
    SHARE_CARD_TYPE,
    /**
     * The chosen permanents must share at least one permanent type (artifact, battle, creature,
     * enchantment, land or planeswalker); a shared nonpermanent type such as kindred does not
     * satisfy it (e.g. Role Reversal).
     */
    SHARE_PERMANENT_TYPE,
    /**
     * Every permanent chosen after the first target must be controlled by the first target — the
     * first target itself when it is a player, otherwise the controller of the first target
     * permanent (e.g. Chandra, Pyromaster's "up to one target creature that player or that
     * planeswalker's controller controls").
     */
    CONTROLLED_BY_FIRST_TARGET,
    /**
     * Every permanent chosen after the first must have mana value less than or equal to the first target's
     * (Puca's Mischief: "target nonland permanent you
     * control and target nonland permanent an opponent controls with equal or lesser mana value").
     */
    MANA_VALUE_AT_MOST_FIRST_TARGET,
    /**
     * Every permanent chosen after the first must have power less than or equal to the first target's (Spawnbroker:
     * "target creature you control and target creature with power less than or equal to that creature's power an
     * opponent controls").
     */
    POWER_AT_MOST_FIRST_TARGET,
    /** Every permanent chosen after the first must be controlled by a player the first target dealt combat damage to this combat. */
    CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT,
    /** Every permanent chosen after the first must be attached to the first target. */
    ATTACHED_TO_FIRST_TARGET,
    /** Every creature chosen after the first target must have been blocked by the first target this turn. */
    BLOCKED_BY_FIRST_TARGET,
    /**
     * At most two of the chosen permanents may be creatures and at most two may be lands
     * ("Untap up to two target creatures and up to two target lands" — Nissa, Genesis Mage +2).
     * Dual-typed permanents (creature lands) may be assigned to either quota.
     */
    AT_MOST_TWO_CREATURES_AND_TWO_LANDS,
    /** At most two chosen targets may be creatures and at most two may be players. */
    AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS,
    /** At most one chosen target may be assigned to each of the artifact, creature, and land slots. */
    AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND,
    /** At most one chosen target may be assigned to each of the artifact, creature, enchantment, and planeswalker slots. */
    AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER,
    /** At most one chosen target may be assigned to each of the artifact, creature, enchantment, planeswalker, and land slots. */
    AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND,
    /**
     * At most one chosen target for each player ("for each opponent, up to one target creature that player controls").
     * Each target stays tied to the player it was chosen for ({@link #tiesTargetsToPlayers()}).
     */
    AT_MOST_ONE_PER_CONTROLLER,
    /**
     * The chosen permanents must be controlled by different players ("two target creatures controlled by different
     * players", Run Away Together): a relation between the targets, whoever controls them, checked again on resolution.
     */
    DIFFERENT_CONTROLLERS,
    /** One target must be chosen for each player who controls at least one legal target. */
    ONE_PER_CONTROLLER_IF_ABLE,
    /** Exactly one permanent controlled by each opponent must be targeted. */
    ONE_PER_OPPONENT,
    /** One permanent controlled by each opponent who controls a legal target must be targeted (Sylvan Primordial). */
    ONE_PER_OPPONENT_IF_ABLE,
    /**
     * Exactly one permanent controlled by each player must be targeted, the controller included. If any player
     * controls no legal target, the ability has too few targets and is removed (Vaevictis Asmadi, the Dire).
     */
    ONE_PER_PLAYER,
    /** At most one chosen graveyard card may be an instant and at most one may be a sorcery. */
    AT_MOST_ONE_INSTANT_AND_ONE_SORCERY,
    /** At most one chosen graveyard card may be a creature and at most one may be a land. */
    AT_MOST_ONE_CREATURE_AND_ONE_LAND,
    /** The second target must be another creature or land of the Aura's current host type. */
    SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST,
    /** At most one selected card may be assigned to each color. */
    AT_MOST_ONE_PER_COLOR,
    /** The chosen graveyard cards must have different mana values. */
    DIFFERENT_MANA_VALUES,
    /** The chosen targets must have different names. */
    DIFFERENT_NAMES,
    /** Every chosen target must be a different object or player, including across modes. */
    DISTINCT_TARGETS,
    /** Every chosen graveyard card must be in the same graveyard; non-card targets are ignored (Waste Management). */
    SINGLE_GRAVEYARD;

    /**
     * Whether each target is one "that player controls" for a player the phrase names in turn ("for each player", "for
     * each opponent"): a target that has changed controllers since it was chosen is illegal (CR 608.2b), and the others
     * don't become illegal with it.
     */
    public boolean tiesTargetsToPlayers() {
        return switch (this) {
            case AT_MOST_ONE_PER_CONTROLLER, ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT, ONE_PER_OPPONENT_IF_ABLE,
                 ONE_PER_PLAYER -> true;
            default -> false;
        };
    }

    /** Whether a target must be chosen for each player, or each opponent, who controls one that can be chosen. */
    public boolean requiresTargetForEachPlayer() {
        return tiesTargetsToPlayers() && this != AT_MOST_ONE_PER_CONTROLLER;
    }
}
