package com.github.laxika.magicalvibes.model.condition;

/**
 * A condition about how the spell was cast, or how the permanent it became entered: from which zone, for which cost,
 * with which optional costs paid, what its caster controlled then.
 */
public sealed interface CastCondition extends Condition permits
        BeholdCostPaid,
        BuybackPaid,
        CastDuringMainPhase,
        CastForAlternateCost,
        CastForForetellCost,
        CastForMadnessCost,
        CastForProwlCost,
        CastForSpectacleCost,
        CastFromZone,
        CastNotFromHand,
        CastUsingWebSlinging,
        CasualtyCostPaid,
        CollectEvidenceCostPaid,
        ControlledCommanderAsCast,
        ControlledDragonAsCast,
        ControlledFaerieAsCast,
        ControlledModifiedCreatureAsCast,
        ControlledMountAsCast,
        EnteredFromZone,
        GiftPromised,
        Kicked,
        NoManaSpentToCast,
        NotKicked,
        Overloaded,
        PutCounterCostPaid,
        RevealCardFromHandCostPaid,
        TeamworkCostPaid,
        WasCast,
        WaterbendCostPaid {
}
