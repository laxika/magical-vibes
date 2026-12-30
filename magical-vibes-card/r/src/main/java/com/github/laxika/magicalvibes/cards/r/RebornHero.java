package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TOR", collectorNumber = "14")
public class RebornHero extends Card {

    public RebornHero() {
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsInGraveyardAtLeast(7),
                new GrantTriggeredAbilityEffect(
                        new TriggeredAbility(Triggers.dies(ObjectRelation.THIS),
                        UnlessPaysEffect.youMayPay("{W}{W}", new PutCardsOntoBattlefieldEffect(
                                Subjects.sourceObjectCard())
                                .underControlOf(Subjects.you()))
                                        .withPrompt("Pay {W}{W} to return Reborn Hero to the battlefield?")),
                        Subjects.source())));
    }
}
