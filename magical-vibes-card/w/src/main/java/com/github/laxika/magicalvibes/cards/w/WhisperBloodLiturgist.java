package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "111")
@CardRegistration(set = "CMM", collectorNumber = "198")
public class WhisperBloodLiturgist extends Card {

    public WhisperBloodLiturgist() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.of(2, new PermanentIsCreaturePredicate()),
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                                CardType.CREATURE))),
                "{T}, Sacrifice two creatures: Return target creature card from your graveyard to the battlefield."
        ));
    }
}
