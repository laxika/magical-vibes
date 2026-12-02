package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;

@CardRegistration(set = "DFT", collectorNumber = "224")
public class SkyserpentSeeker extends Card {

    public SkyserpentSeeker() {
        CardTypePredicate landCard = new CardTypePredicate(CardType.LAND);
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}",
                List.of(
                        new RevealCardsFromTopUntilEffect(Subjects.you(), landCard, new Fixed(2)),
                        new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(landCard)).enteringTapped(),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.restRevealedThisWay(landCard)),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)
                ),
                "Exhaust — {4}: Reveal cards from the top of your library until you reveal two land cards. "
                        + "Put those land cards onto the battlefield tapped and the rest on the bottom of your library "
                        + "in a random order. Put a +1/+1 counter on this creature. (Activate each exhaust ability only once.)"
        ).withMaxActivationsPerGame(1).withExhaust());
    }
}
