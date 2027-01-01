package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "225")
@CardRegistration(set = "DBL", collectorNumber = "225")
public class GhoulcallersHarvest extends Card {

    public GhoulcallersHarvest() {
        CardsInGraveyard creatureCards = new CardsInGraveyard(
                new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER);
        addSpellEffect(CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE)
                .withAmount(new HalvedRoundedUp(creatureCards)).withKeywords(Keyword.DECAYED)
                .withAbilities(List.of(
                        StaticAbility.of(new CantBlockEffect()),
                        new TriggeredAbility(Triggers.attacks(),
                                RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endOfCombat(),
                                        SacrificeSelfEffect.ofTriggeringPermanent())))));
        addCastingOption(new FlashbackCast("{3}{B}{G}"));
    }
}
