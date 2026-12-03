package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "9")
@CardRegistration(set = "MPS", collectorNumber = "1")
@CardRegistration(set = "KLR", collectorNumber = "12")
@CardRegistration(set = "MOC", collectorNumber = "176")
@CardRegistration(set = "AFC", collectorNumber = "65")
@CardRegistration(set = "C20", collectorNumber = "80")
@CardRegistration(set = "NEC", collectorNumber = "81")
public class CataclysmicGearhulk extends Card {

    public CataclysmicGearhulk() {
        PermanentSubject nonland = Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentNotPredicate(new PermanentIsLandPredicate()));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), nonland,
                        "an artifact, a creature, an enchantment, and a planeswalker",
                        ChoosePermanentsEffect.Each.ofCardTypes(List.of(CardType.ARTIFACT, CardType.CREATURE,
                                CardType.ENCHANTMENT, CardType.PLANESWALKER))),
                new SacrificeSelfEffect(Subjects.except(nonland, Subjects.thisWay(StepKind.CHOOSE)),
                        Subjects.eachPlayer()));
    }
}
