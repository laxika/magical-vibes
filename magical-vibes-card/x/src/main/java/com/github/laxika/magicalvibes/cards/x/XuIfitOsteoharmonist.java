package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "127")
public class XuIfitOsteoharmonist extends Card {

    public XuIfitOsteoharmonist() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                        CardType.CREATURE))
                        .enteringWith(
                                new GrantSubtypeEffect(CardSubtype.SKELETON, Subjects.target()),
                                new LosesAllAbilitiesEffect(Subjects.target(), Duration.PERMANENT))),
                "Return target creature card from your graveyard to the battlefield. It's a Skeleton in addition to its other types and has no abilities. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
