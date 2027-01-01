package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.condition.EnchantedPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "HOC", collectorNumber = "39")
@CardRegistration(set = "HOC", collectorNumber = "79")
public class AndRilFlameOfTheWest extends Card {

    public AndRilFlameOfTheWest() {
        addStaticEffect(new StaticBoostEffect(3, 1, Subjects.attachedCreature()));

        CreateTokenEffect spirits = CreateTokenEffect.creature("Spirit", 1, 1, CardColor.WHITE, CardSubtype.SPIRIT)
                .withAmount(2).withKeywords(Keyword.FLYING).tapped();
        CreateTokenEffect attackingSpirits =
                CreateTokenEffect.creature("Spirit", 1, 1, CardColor.WHITE, CardSubtype.SPIRIT).withAmount(2)
                        .withKeywords(Keyword.FLYING).tappedAndAttacking();
        addTrigger(Triggers.attacks(), new ConditionalReplacementEffect(
                new EnchantedPermanentMatches(
                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY),
                        "equipped creature is legendary"),
                spirits, attackingSpirits));

        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
