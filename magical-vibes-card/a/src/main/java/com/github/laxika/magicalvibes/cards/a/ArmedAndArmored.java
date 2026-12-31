package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "NEC", collectorNumber = "80")
@CardRegistration(set = "KHM", collectorNumber = "379")
public class ArmedAndArmored extends Card {

    public ArmedAndArmored() {
        addSpellEffect(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantCardTypeEffect.adds(CardType.CREATURE),
                Subjects.controlledBy(Subjects.you(), new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))));
        addSpellEffect(ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(),
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.DWARF)))), "a Dwarf you control").keptApart());
        PermanentSubject dwarf = Subjects.thisWay(StepKind.CHOOSE_APART);
        addSpellEffect(ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.you(),
                        new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)), "any number of Equipment you control")
                .thatCanBeAttachedTo(dwarf));
        addSpellEffect(new AttachSourceEquipmentToTargetCreatureEffect(Subjects.thisWay(StepKind.CHOOSE), dwarf));
    }
}
