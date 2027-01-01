package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseCardFromHandAndApplyPerpetualPowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YMKM", collectorNumber = "1")
public class ScrutinyOfTheGuildpact extends Card {

    public ScrutinyOfTheGuildpact() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                ChooseCardFromHandAndApplyPerpetualPowerToughnessEffect.incorporating(
                        new CardTypePredicate(CardType.CREATURE), "{W}", detectiveToken()),
                "Choose a creature card in your hand to perpetually incorporate {W}?"));
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl(),
                new PermanentIsMulticoloredPredicate()));
    }

    private static CreateTokenEffect detectiveToken() {
        return CreateTokenEffect.creature("Detective", 2, 2, List.of(CardColor.WHITE, CardColor.BLUE),
                CardSubtype.DETECTIVE);
    }
}
