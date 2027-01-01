package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSourceControllerPredicate;


@CardRegistration(set = "MAR", collectorNumber = "31")
@CardRegistration(set = "OMB", collectorNumber = "31")
@CardRegistration(set = "C15", collectorNumber = "32")
@CardRegistration(set = "CMM", collectorNumber = "272")
@CardRegistration(set = "CMM", collectorNumber = "553")
@CardRegistration(set = "CMM", collectorNumber = "647")
@CardRegistration(set = "DSC", collectorNumber = "169")
@CardRegistration(set = "FDC", collectorNumber = "187")
public class Arachnogenesis extends Card {

    public Arachnogenesis() {
        // Create one 1/2 green Spider creature token with reach for each creature attacking you.
        addSpellEffect(CreateTokenEffect.creature("Spider", 1, 2, CardColor.GREEN, CardSubtype.SPIDER)
                .withAmount(new PermanentCount(new PermanentIsAttackingSourceControllerPredicate(), CountScope.ANY_PLAYER))
                .withKeywords(Keyword.REACH));

        // Prevent all combat damage that would be dealt this turn by non-Spider creatures.
        addSpellEffect(PreventDamageEffect.allCombatExcept(
                new PermanentHasSubtypePredicate(CardSubtype.SPIDER)));
    }
}
