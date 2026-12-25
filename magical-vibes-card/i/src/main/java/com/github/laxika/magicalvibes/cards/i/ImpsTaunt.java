package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.BuybackPaid;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

/**
 * Buyback {3} — an optional additional cost that returns the spell to its owner's hand as it
 * resolves (CR 702.27).
 * <p>
 * The creature is not forced to attack any particular player or planeswalker.
 */
@CardRegistration(set = "TMP", collectorNumber = "138")
public class ImpsTaunt extends Card {

    public ImpsTaunt() {
        addStaticEffect(new BuybackEffect("{3}"));
        addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target()));
        addSpellEffect(new ConditionalEffect(new BuybackPaid(), ReturnToHandEffect.selfSpell()));
        target(TargetFilters.creature());
    }
}
