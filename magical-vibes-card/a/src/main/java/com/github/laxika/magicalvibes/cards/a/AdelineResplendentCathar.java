package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEachOpponentEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "1")
@CardRegistration(set = "FCA", collectorNumber = "1")
@CardRegistration(set = "DBL", collectorNumber = "1")
@CardRegistration(set = "MOC", collectorNumber = "167")
@CardRegistration(set = "TDC", collectorNumber = "108")
public class AdelineResplendentCathar extends Card {

    public AdelineResplendentCathar() {
        PermanentCount creaturesYouControl =
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER);
        addStaticEffect(new SetPowerToughnessToAmountEffect(creaturesYouControl, new Fixed(4)));

        CreateTokenEffect humanToken = new CreateTokenEffect(
                1, "Human", 1, 1, CardColor.WHITE, List.of(CardSubtype.HUMAN), true);
        addTrigger(Triggers.youAttack(),
                CreateTokensAttackingEachOpponentEffect.orTheirPlaneswalkers(humanToken));
    }
}
