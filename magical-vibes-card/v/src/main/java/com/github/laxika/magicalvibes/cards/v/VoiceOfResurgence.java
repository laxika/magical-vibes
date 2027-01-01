package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DGM", collectorNumber = "114")
@CardRegistration(set = "MM3", collectorNumber = "200")
@CardRegistration(set = "SLD", collectorNumber = "1258")
@CardRegistration(set = "2XM", collectorNumber = "227")
@CardRegistration(set = "EA3", collectorNumber = "14")
public class VoiceOfResurgence extends Card {

    public VoiceOfResurgence() {
        // Whenever an opponent casts a spell during your turn and when this creature dies,
        // create a green and white Elemental creature token with "This token's power and
        // toughness are each equal to the number of creatures you control."
        DynamicAmount creaturesYouControl =
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER);
        CreateTokenEffect token =
                CreateTokenEffect.creature("Elemental", 0, 0, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.ELEMENTAL)
                        .withAbilities(List.of(StaticAbility.of(new SetPowerToughnessToAmountEffect(creaturesYouControl, creaturesYouControl))));

        addTrigger(Triggers.opponentCastsSpell().duringYourTurn(), token);
        addTrigger(Triggers.dies(ObjectRelation.THIS), token);
    }
}
