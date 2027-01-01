package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;


@CardRegistration(set = "C16", collectorNumber = "9")
@CardRegistration(set = "CM2", collectorNumber = "43")
public class GripOfPhyresis extends Card {

    public GripOfPhyresis() {
        target(new PermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                "Target must be an Equipment"
        )).addSpellEffect(SequenceEffect.of(
                new GainControlOfTargetEffect(Duration.PERMANENT),
                CreateTokenEffect.creature("Phyrexian Germ", 0, 0, CardColor.BLACK,
                        CardSubtype.PHYREXIAN, CardSubtype.GERM),
                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.target())));
    }
}
