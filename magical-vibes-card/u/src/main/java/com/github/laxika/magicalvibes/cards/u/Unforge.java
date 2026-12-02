package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

@CardRegistration(set = "DST", collectorNumber = "71")
public class Unforge extends Card {

    public Unforge() {
        // Destroy target Equipment. If that Equipment was attached to a creature, Unforge deals 2 damage to that
        // creature: the one it was attached to as it was destroyed, read as it last existed if it left (CR 608.2h).
        PermanentHasSubtypePredicate equipment = new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT);
        target(new PermanentPredicateTargetFilter(equipment, "Target must be an Equipment"))
                .addSpellEffect(new DestroyTargetPermanentEffect(equipment))
                .addSpellEffect(DealDamageEffect.to(
                        Subjects.attachedTo(Subjects.target(), new PermanentIsCreaturePredicate()), 2));
    }
}
