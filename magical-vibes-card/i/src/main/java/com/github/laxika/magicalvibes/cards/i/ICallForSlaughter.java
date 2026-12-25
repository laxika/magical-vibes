package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DSC", collectorNumber = "337")
public class ICallForSlaughter extends Card {

    public ICallForSlaughter() {
        List<Ability> tokenEffects =
                List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(1)));

        addSpellEffect(new CreateTokenEffect(
                CardType.CREATURE, 3, "Devil", 1, 1, CardColor.RED, null,
                List.of(CardSubtype.DEVIL), Set.of(), Set.of(), false, false,
                tokenEffects, List.of(), false, false, false, 0, Set.of(Keyword.HASTE)));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1).toAnyPermanentOrPlayer()));
    }
}
