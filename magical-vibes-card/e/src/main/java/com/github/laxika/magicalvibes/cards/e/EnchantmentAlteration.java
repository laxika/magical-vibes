package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import java.util.List;

@CardRegistration(set = "CHR", collectorNumber = "19")
@CardRegistration(set = "USG", collectorNumber = "72")
@CardRegistration(set = "LEG", collectorNumber = "53")
public class EnchantmentAlteration extends Card {

    public EnchantmentAlteration() {
        // "Of that type" is creature, land or, for an Aura on a creature that is also a land, either of them.
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsAuraAttachedToCreaturePredicate(), new PermanentIsAuraAttachedToLandPredicate())),
                "Target must be an Aura attached to a creature or land"))
                .addSpellEffect(AttachSourceEquipmentToTargetCreatureEffect.targetToAnother(
                        Subjects.allOf(othersIfHostIs(new PermanentIsCreaturePredicate()),
                                othersIfHostIs(new PermanentIsLandPredicate())),
                        "another permanent of that type"));
    }

    /** The other permanents of {@code type} when the target Aura is attached to one, none otherwise. */
    private static PermanentSubject othersIfHostIs(PermanentPredicate type) {
        return Subjects.otherPermanentsSharing(Subjects.attachedTo(Subjects.targetDeclaredElsewhere(), type),
                PermanentSubject.OtherPermanentsSharing.SharedQuality.CARD_TYPE, type);
    }
}
