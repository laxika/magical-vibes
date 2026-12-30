package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "132")
@CardRegistration(set = "MOM", collectorNumber = "362")
public class BloodfeatherPhoenix extends Card {

    public BloodfeatherPhoenix() {
        addStaticEffect(new CantBlockEffect());
        addTrigger(new TriggerCondition(Triggers.instantOrSorceryYouControlDealsDamage()
                        .to(Recipient.playerOr(DamagedPlayer.OPPONENT, new PermanentIsBattlePredicate())),
                        AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT,
                UnlessPaysEffect.youMayPay("{R}", SequenceEffect.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.UNTIL_END_OF_TURN))).withPrompt("Pay {R} to return Bloodfeather Phoenix from your graveyard to the battlefield?"));
    }
}
