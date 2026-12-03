package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "EXO", collectorNumber = "3")
@CardRegistration(set = "TPR", collectorNumber = "8")
@CardRegistration(set = "V14", collectorNumber = "3")
public class Cataclysm extends Card {

    public Cataclysm() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), Subjects.allPermanents(),
                "an artifact, a creature, an enchantment, and a land", ChoosePermanentsEffect.Each.ofCardTypes(
                        List.of(CardType.ARTIFACT, CardType.CREATURE, CardType.ENCHANTMENT, CardType.LAND))));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allPermanents(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
