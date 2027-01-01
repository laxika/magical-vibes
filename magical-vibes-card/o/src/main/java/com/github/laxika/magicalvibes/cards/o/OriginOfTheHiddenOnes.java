package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ACR", collectorNumber = "36")
public class OriginOfTheHiddenOnes extends Card {

    public OriginOfTheHiddenOnes() {
        addTrigger(Triggers.chapter(1), DealDamageEffect.toAnyTarget(4));
        addTrigger(Triggers.chapter(2),
                CreateTokenEffect.creature("Assassin", 1, 1, CardColor.BLACK, CardSubtype.ASSASSIN).withAmount(2)
                        .withKeywords(Keyword.MENACE));
        addTrigger(Triggers.chapter(3), new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(
                Triggers.creatureYouControlAttacks().withFilter(new PermanentHasSubtypePredicate(CardSubtype.ASSASSIN)),
                new CreateTokensAttackingEffect(1,
                        CreateTokenEffect.creature("Assassin", 1, 1, CardColor.BLACK, CardSubtype.ASSASSIN)
                                .withKeywords(Keyword.MENACE).tappedAndAttacking()))));
    }
}
