package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "226")
public class WidespreadBrutality extends Card {

    public WidespreadBrutality() {
        addSpellEffect(new AmassGoblinsEffect(2, CardSubtype.ZOMBIE));

        PermanentPredicate nonArmyCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.ARMY))));
        // "The Army you amassed" is the Army the amass step chose (CR 701.47c); it is the source of the damage.
        addSpellEffect(DealDamageEffect.toEachOther(Subjects.thisWay(StepKind.CHOOSE),
                Subjects.controlledBy(Subjects.eachPlayer(), nonArmyCreature), new SourcePower()));
    }
}
