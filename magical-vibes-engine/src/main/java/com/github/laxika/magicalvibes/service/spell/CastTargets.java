package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;

import java.util.List;
import java.util.UUID;

/**
 * The targets a cast announces (CR 601.2c) and what the cast learns about them, filled while its target phases run.
 * The target shape phase rearranges the announced targets into the places the spell's effects and target groups read
 * them from and prices them; the target legality phase checks them, may reorder the target list into its target
 * groups and works out which zone the spell targets in. The announced targets the cost checks read stay separate in
 * the cast's own announced target list.
 */
final class CastTargets {

    /** The single target, or null when the spell has none or carries its targets in {@link #targetIds}. */
    UUID targetId;

    /** The target list, in the order the spell's target groups read it. */
    List<UUID> targetIds;

    /** The sizes of the spell and permanent groups of a spell with two variable target groups, or empty. */
    List<Integer> variableMixedTargetGroupSizes = List.of();

    /** The spell's effects for the chosen kicker, overload and teamwork branches, which decide its targets. */
    List<CardEffect> targetingSpellEffects;

    /** Whether one of the spell's effects targets a spell on the stack. */
    boolean unwrappedNeedsSpellTarget;

    /** Whether the spell needs a permanent or player target. */
    boolean unwrappedNeedsTarget;

    /** Whether every effect that targets a spell may target a permanent instead. */
    boolean allSpellTargetsAlsoAllowPermanents;

    /** Whether the spell targets more than one spell on the stack. */
    boolean multipleSpellTargets;

    /** Whether the spell targets both a spell on the stack and permanents, through the target list. */
    boolean mixedSpellAndPermanentTargets;

    /** Whether the spell's first target group targets a spell on the stack. */
    boolean firstDeclaredGroupTargetsSpell;

    /** Whether the spell has a variable spell group followed by a variable permanent group. */
    boolean variableMixedTargetGroups;

    /** How many of the target list's leading targets are spells, for a spell with variable mixed target groups. */
    int variableMixedStackTargetCount;

    /** Whether the spell targets a spell on the stack with this cast. */
    boolean targetingSpellOnStack;

    /** The targets the cost changes that read targets see, which a divided-damage spell announces as assignments. */
    List<UUID> targetingCostTargetIds;

    /** The generic mana the chosen targets add to the spell's cost (CR 601.2f). */
    int targetingTax;

    /** The generic mana a hand alternative cost adds for the chosen targets, including each target beyond the first. */
    int handAlternativeCostTargetIncrease;

    /** The mana a hand alternative cost adds for each target beyond the first and for escalate. */
    String handAlternativeCostManaSuffix;

    /** Whether one of the spell's effects targets a graveyard card through a target group. */
    boolean hasBoundGraveyardTargetGroup;

    /** Whether the spell returns one targeted graveyard card that no target group carries. */
    boolean needsSingleGraveyardTargeting;

    /** Whether another of the spell's effects targets a graveyard card that no target group carries. */
    boolean needsGraveyardEffectTargeting;

    /** Whether one of the spell's effects targets a card in a hand. */
    boolean needsHandTargeting;

    /** Whether the spell targets a card in its caster's graveyard or in exile. */
    boolean needsGraveyardOrExileTargeting;

    /** The zone a graveyard-or-exile target is in, or null. */
    Zone graveyardOrExileTargetZone;

    /** Whether one of the spell's effects targets a card in exile. */
    boolean needsExileTargeting;

    /** Whether the single target is a card in exile. */
    boolean targetIsExiledCard;

    /** Whether the target list holds a graveyard card. */
    boolean hasGraveyardTargetInTargetIds;

    /** Whether the single target is a graveyard card. */
    boolean targetIsGraveyardCard;

    /** The sizes of the target groups the target list was sorted into, or empty. */
    List<Integer> modalTargetGroupSizes;

    /** The spell's effect returning target graveyard cards to the battlefield, or null. */
    ReturnTargetCardsFromGraveyardToBattlefieldEffect returnToBattlefieldEffect;

    /** The caster's graveyard as it was before costs were paid, when the spell returns X cards from it, else empty. */
    List<UUID> graveyardIdsBeforeCosts;

    /**
     * Starts the targets as announced.
     *
     * @param targetId  the announced single target, or null
     * @param targetIds the announced target list
     */
    CastTargets(UUID targetId, List<UUID> targetIds) {
        this.targetId = targetId;
        this.targetIds = targetIds;
    }
}
