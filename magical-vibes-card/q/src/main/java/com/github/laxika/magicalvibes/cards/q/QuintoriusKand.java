package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LCI", collectorNumber = "238")
@CardRegistration(set = "LCI", collectorNumber = "307")
@CardRegistration(set = "LCI", collectorNumber = "352")
public class QuintoriusKand extends Card {

    public QuintoriusKand() {
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryCastFromZonePredicate(Zone.EXILE)),
                DealDamageEffect.to(Subjects.eachOpponent(), 2),
                new GainLifeEffect(2));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new CreateTokenEffect("Spirit", 3, 2, CardColor.RED,
                        Set.of(CardColor.RED, CardColor.WHITE), List.of(CardSubtype.SPIRIT))),
                "+1: Create a 3/2 red and white Spirit creature token."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new DiscoverEffect(4)),
                "-3: Discover 4."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        ExileCardsEffect.cards(Subjects.anyNumberOfTargetGraveyardCards(null,
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                        new AwardManaEffect(ManaColor.RED, new AmountThisWay(StepKind.EXILE)),
                        AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE))
                ),
                "-6: Exile any number of target cards from your graveyard. Add {R} for each card exiled this way. You may play those cards this turn.",
                null,
                -6,
                null,
                null,
                List.of(new GraveyardCardPredicateTargetFilter(
                        null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                0,
                Integer.MAX_VALUE
        ));
    }
}
