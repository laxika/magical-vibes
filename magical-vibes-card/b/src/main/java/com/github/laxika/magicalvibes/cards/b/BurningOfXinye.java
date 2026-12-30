package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "PTK", collectorNumber = "104")
@CardRegistration(set = "VMA", collectorNumber = "151")
@CardRegistration(set = "V14", collectorNumber = "2")
@CardRegistration(set = "ME3", collectorNumber = "89")
public class BurningOfXinye extends Card {

    public BurningOfXinye() {
        // You destroy four lands you control...
        addSpellEffect(ChoosePermanentsEffect.exactly(4,
                Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()),
                "four lands you control to destroy").toDestroy());
        addSpellEffect(new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
        // ...then target opponent destroys four lands they control...
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(ChoosePermanentsEffect.exactly(4,
                Subjects.controlledBy(Subjects.targetPlayerDeclaredElsewhere(), new PermanentIsLandPredicate()),
                "four lands you control to destroy").chosenBy(Subjects.targetPlayer()).toDestroy());
        addSpellEffect(new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
        // ...then Burning of Xinye deals 4 damage to each creature.
        addSpellEffect(DealDamageEffect.toEachCreature(4));
    }
}
