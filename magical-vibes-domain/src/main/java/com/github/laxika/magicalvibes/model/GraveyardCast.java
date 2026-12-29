package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;

/**
 * "You may cast this card from your graveyard." Uses the card's normal mana cost
 * (unless {@code alternateManaCost} overrides it) and does not exile after resolution
 * (unlike flashback). The card goes to the graveyard normally if it dies or is countered,
 * allowing repeated graveyard casts.
 *
 * @param controllerControlsPredicate optional condition requiring the casting
 *                                     player to control a matching permanent
 * @param alternateManaCost           optional mana cost paid <em>rather than</em> the card's normal
 *                                     mana cost when cast from the graveyard (e.g. Worldheart Phoenix's
 *                                     "by paying {W}{U}{B}{R}{G}"); {@code null} = pay the normal cost
 * @param costs                       additional costs that must be paid when using this permission
 * @param availabilityCondition       optional condition that must be true to cast from the graveyard
 * @param onlyFromGraveyard            whether the card cannot be cast from any other zone
 * @param exileAfterResolution         whether the spell is exiled instead of returning to the graveyard
 * @param escape                       whether this casting option is an escape permission
 * @param mutate                       whether the spell is cast using its mutate ability, so {@code alternateManaCost}
 *                                     is its mutate cost and it becomes a mutating creature spell (CR 702.140a)
 */
public record GraveyardCast(PermanentPredicate controllerControlsPredicate, String alternateManaCost,
                            List<CostEffect> costs, Condition availabilityCondition,
                            boolean onlyFromGraveyard, boolean exileAfterResolution, boolean escape,
                            boolean mutate)
        implements CastingOption {

    public GraveyardCast {
        costs = costs == null ? List.of() : List.copyOf(costs);
    }

    public GraveyardCast(PermanentPredicate controllerControlsPredicate, String alternateManaCost,
                         List<CostEffect> costs, Condition availabilityCondition,
                         boolean onlyFromGraveyard, boolean exileAfterResolution, boolean escape) {
        this(controllerControlsPredicate, alternateManaCost, costs, availabilityCondition,
                onlyFromGraveyard, exileAfterResolution, escape, false);
    }

    public GraveyardCast(PermanentPredicate controllerControlsPredicate, String alternateManaCost,
                         List<CostEffect> costs, Condition availabilityCondition) {
        this(controllerControlsPredicate, alternateManaCost, costs, availabilityCondition, false, false, false);
    }

    public GraveyardCast(PermanentPredicate controllerControlsPredicate, String alternateManaCost,
                         List<CostEffect> costs, Condition availabilityCondition,
                         boolean onlyFromGraveyard, boolean exileAfterResolution) {
        this(controllerControlsPredicate, alternateManaCost, costs, availabilityCondition,
                onlyFromGraveyard, exileAfterResolution, false);
    }

    public GraveyardCast() {
        this(null, null, List.of(), null, false, false, false);
    }

    public GraveyardCast(PermanentPredicate controllerControlsPredicate) {
        this(controllerControlsPredicate, null, List.of(), null, false, false, false);
    }

    public GraveyardCast(String alternateManaCost) {
        this(null, alternateManaCost, List.of(), null, false, false, false);
    }

    public GraveyardCast(Condition availabilityCondition) {
        this(null, null, List.of(), availabilityCondition, false, false, false);
    }

    public GraveyardCast(PermanentPredicate controllerControlsPredicate, String alternateManaCost,
                         List<CostEffect> costs) {
        this(controllerControlsPredicate, alternateManaCost, costs, null, false, false, false);
    }

    public GraveyardCast(List<CostEffect> costs) {
        this(null, null, costs, null, false, false, false);
    }

    public static GraveyardCast castOnlyFromGraveyard() {
        return new GraveyardCast(null, null, List.of(), null, true, false, false);
    }

    /** "You may cast this card from your graveyard using its mutate ability", whose cost is {@code manaCost}. */
    public static GraveyardCast mutate(String manaCost) {
        return new GraveyardCast(null, manaCost, List.of(), null, false, false, false, true);
    }

    @Override
    public ManaCastingCost mana() {
        return alternateManaCost == null ? null : new ManaCastingCost(alternateManaCost);
    }
}
