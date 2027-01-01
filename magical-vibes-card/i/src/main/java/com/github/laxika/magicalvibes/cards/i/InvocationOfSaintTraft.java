package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SOI", collectorNumber = "246")
public class InvocationOfSaintTraft extends Card {

    public InvocationOfSaintTraft() {
        // Enchanted creature has "Whenever this creature attacks, create a 4/4 white Angel
        // creature token with flying that's tapped and attacking. Exile that token at end of
        // combat."
        target(TargetFilters.creature())
                .addStaticEffect(new GrantTriggeredAbilityEffect(new TriggeredAbility(Triggers.attacks(),
                        CreateTokenEffect.creature("Angel", 4, 4, CardColor.WHITE, CardSubtype.ANGEL)
                                .withKeywords(Keyword.FLYING).tappedAndAttacking().exiledAtEndOfCombat()),
                        Subjects.attachedCreature()));
    }
}
