package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttachedToControlledCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "114")
public class TwistedSewerWitch extends Card {

    public TwistedSewerWitch() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Rat", 1, 1, CardColor.BLACK, CardSubtype.RAT)
                        .withAbilities(List.of(StaticAbility.of(new CantBlockEffect()))),
                new CreateTokensAttachedToControlledCreaturesEffect(
                        wickedRoleToken(), new PermanentHasSubtypePredicate(CardSubtype.RAT)));
    }

    private static CreateTokenEffect wickedRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Wicked", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(
                        StaticAbility.of(new StaticBoostEffect(1, 1, Subjects.attachedCreature())),
                        new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new LoseLifeEffect(1, Subjects.eachOpponent()))));
    }
}
