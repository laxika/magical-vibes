package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;


@CardRegistration(set = "LCI", collectorNumber = "271")
@CardRegistration(set = "LCI", collectorNumber = "346")
@CardRegistration(set = "EOS", collectorNumber = "13")
@CardRegistration(set = "EOS", collectorNumber = "58")
@CardRegistration(set = "EOS", collectorNumber = "103")
@CardRegistration(set = "EOS", collectorNumber = "148")
public class EchoingDeeps extends Card {

    public EchoingDeeps() {
        addStaticEffect(CopyPermanentOnEnterEffect.ofGraveyardCard(new CardTypePredicate(CardType.LAND), "land card")
                .except(CopyExceptions.withSubtypes(CardSubtype.CAVE)).tapped());
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));
    }
}
