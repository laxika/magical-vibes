package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "107")
public class StructuralCollapse extends Card {

    public StructuralCollapse() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.targetPlayerDeclaredElsewhere(),
                        Subjects.allPermanents(), "an artifact and a land to sacrifice",
                        ChoosePermanentsEffect.Each.ofCardTypes(List.of(CardType.ARTIFACT, CardType.LAND)))
                .asManyAsPossible().toSacrifice());
        addSpellEffect(new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.targetPlayer()));
        addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 2));
    }
}
