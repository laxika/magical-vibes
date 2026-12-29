package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainActivatedAbilitiesOfExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MBS", collectorNumber = "118")
public class MyrWelder extends Card {

    public MyrWelder() {
        // Imprint — {T}: Exile target artifact card from a graveyard.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.ARTIFACT),
                                GraveyardSearchScope.ALL_GRAVEYARDS))
                                .imprintingOnSource()),
                "{T}: Exile target artifact card from a graveyard."
        ));

        // Myr Welder has all activated abilities of all cards exiled with it.
        addStaticEffect(new GainActivatedAbilitiesOfExiledCardsEffect(
                Subjects.exiledWithSourceBy(CardSubject.ExiledWithSource.IMPRINT, null)));
    }
}
