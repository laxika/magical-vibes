package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "78")
@CardRegistration(set = "ACR", collectorNumber = "126")
public class YggdrasilRebirthEngine extends Card {

    public YggdrasilRebirthEngine() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.ownAllMatchingWithSource(
                        new CardTypePredicate(CardType.CREATURE)));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new ExileTopCardsToSourceEffect(3, false)),
                "{T}: Exile the top three cards of your library."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(PutCardsOntoBattlefieldEffect.oneOf(
                        Subjects.exiledWithSourceMatching(new CardTypePredicate(CardType.CREATURE))),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution())),
                "{4}, {T}: Put a creature card exiled with Yggdrasil onto the battlefield under your control. "
                        + "It gains haste until end of turn. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
