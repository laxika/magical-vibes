package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantCardCharacteristicsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YDFT", collectorNumber = "3")
public class TurbochargedEscape extends Card {

    public TurbochargedEscape() {
        var vehicle = new PermanentHasSubtypePredicate(CardSubtype.VEHICLE);
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentNotPredicate(vehicle)))));
        addSpellEffect(ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), vehicle),
                "a Vehicle you control"));
        addSpellEffect(new PerpetuallyGrantCardCharacteristicsEffect(
                Set.of(CardType.ARTIFACT, CardType.CREATURE), Set.of(), List.of())
                .to(Subjects.cardsOf(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
