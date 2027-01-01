package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSC", collectorNumber = "337")
public class ICallForSlaughter extends Card {

    public ICallForSlaughter() {
        List<Ability> tokenEffects =
                List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(1)));

        addSpellEffect(CreateTokenEffect.creature("Devil", 1, 1, CardColor.RED, CardSubtype.DEVIL).withAmount(3)
                .withAbilities(tokenEffects).gainingUntilEndOfTurn(Keyword.HASTE));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1).toAnyPermanentOrPlayer()));
    }
}
