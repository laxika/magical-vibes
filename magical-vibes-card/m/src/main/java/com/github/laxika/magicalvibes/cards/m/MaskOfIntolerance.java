package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "138")
public class MaskOfIntolerance extends Card {

    public MaskOfIntolerance() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(controlsAtLeastFourBasicLandTypes()),
                DealDamageEffect.to(Subjects.triggeringPlayer(), 3));
    }

    private static Condition controlsAtLeastFourBasicLandTypes() {
        return new AnyOf(List.of(
                controlsFourBasicLandTypes(CardSubtype.ISLAND, CardSubtype.SWAMP,
                        CardSubtype.MOUNTAIN, CardSubtype.FOREST),
                controlsFourBasicLandTypes(CardSubtype.PLAINS, CardSubtype.SWAMP,
                        CardSubtype.MOUNTAIN, CardSubtype.FOREST),
                controlsFourBasicLandTypes(CardSubtype.PLAINS, CardSubtype.ISLAND,
                        CardSubtype.MOUNTAIN, CardSubtype.FOREST),
                controlsFourBasicLandTypes(CardSubtype.PLAINS, CardSubtype.ISLAND,
                        CardSubtype.SWAMP, CardSubtype.FOREST),
                controlsFourBasicLandTypes(CardSubtype.PLAINS, CardSubtype.ISLAND,
                        CardSubtype.SWAMP, CardSubtype.MOUNTAIN)));
    }

    private static Condition controlsFourBasicLandTypes(CardSubtype first, CardSubtype second,
                                                         CardSubtype third, CardSubtype fourth) {
        return new AllOf(List.of(
                controlsLandOfType(first),
                controlsLandOfType(second),
                controlsLandOfType(third),
                controlsLandOfType(fourth)));
    }

    private static Condition controlsLandOfType(CardSubtype subtype) {
        return Conditions.activePlayer(new ControlsPermanent(new PermanentAllOfPredicate(List.of(
                new PermanentIsLandPredicate(),
                new PermanentHasSubtypePredicate(subtype)))));
    }
}
