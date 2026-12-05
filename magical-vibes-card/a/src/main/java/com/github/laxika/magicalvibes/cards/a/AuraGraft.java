package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

@CardRegistration(set = "10E", collectorNumber = "67")
@CardRegistration(set = "ODY", collectorNumber = "62")
public class AuraGraft extends Card {

    public AuraGraft() {
        // Gain control of target Aura that's attached to a permanent. Attach it to another permanent it can enchant.
        // The new host is chosen as the spell resolves, once you control the Aura; with none, it stays where it is
        // and you still control it (its rulings).
        target(new PermanentPredicateTargetFilter(new PermanentIsAuraAttachedToPermanentPredicate(),
                "Target must be an Aura attached to a permanent"))
                .addSpellEffect(new GainControlOfTargetEffect(Duration.PERMANENT))
                .addSpellEffect(ChoosePermanentsEffect.exactly(1,
                                Subjects.except(Subjects.allPermanents(),
                                        Subjects.attachedTo(Subjects.target(), new PermanentTruePredicate())),
                                "another permanent it can enchant")
                        .thatCanHost(Subjects.target()))
                .addSpellEffect(new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(),
                        Subjects.thisWay(StepKind.CHOOSE)));
    }
}
