package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

/**
 * Stench of Evil — "Destroy all Plains. For each land destroyed this way, Stench of Evil deals 1
 * damage to that land's controller unless they pay {2}."
 *
 * <p>The rider is per destroyed land, not per player: a player who lost three Plains gets three
 * separate {2} decisions, each about a land as it last existed (CR 608.2h); the damage for the
 * unpaid ones is then dealt to each player at once.
 */
@CardRegistration(set = "ICE", collectorNumber = "165")
public class StenchOfEvil extends Card {

    public StenchOfEvil() {
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentHasSubtypePredicate(CardSubtype.PLAINS)));
        PermanentSubject destroyed = Subjects.departedThisWay(StepKind.DESTROY);
        addSpellEffect(UnlessPaysEffect.forEach(destroyed, Subjects.controllerOf(destroyed), new PayManaCost("{2}"),
                unpaid -> DealDamageEffect.eachEvaluatedFor(AmountThisWay.notPaidFor(), Subjects.controllerOf(unpaid))));
    }
}
