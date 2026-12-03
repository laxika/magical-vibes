package com.github.laxika.magicalvibes.cards.t;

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

import java.util.List;

@CardRegistration(set = "ORI", collectorNumber = "38")
@CardRegistration(set = "PIO", collectorNumber = "363")
@CardRegistration(set = "FIC", collectorNumber = "258")
@CardRegistration(set = "SOC", collectorNumber = "182")
@CardRegistration(set = "MSC", collectorNumber = "144")
@CardRegistration(set = "MSC", collectorNumber = "323")
@CardRegistration(set = "C21", collectorNumber = "109")
public class TragicArrogance extends Card {

    public TragicArrogance() {
        PermanentSubject nonland = Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentNotPredicate(new PermanentIsLandPredicate()));
        addSpellEffect(ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(), nonland,
                "an artifact, a creature, an enchantment, and a planeswalker",
                ChoosePermanentsEffect.Each.ofCardTypes(List.of(CardType.ARTIFACT, CardType.CREATURE,
                        CardType.ENCHANTMENT, CardType.PLANESWALKER))));
        addSpellEffect(new SacrificeSelfEffect(Subjects.except(nonland, Subjects.thisWay(StepKind.CHOOSE)),
                Subjects.eachPlayer()));
    }
}
