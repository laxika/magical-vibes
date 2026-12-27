package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ROE", collectorNumber = "206")
@CardRegistration(set = "SLD", collectorNumber = "1895")
public class RealmsUncharted extends Card {

    public RealmsUncharted() {
        addSpellEffect(new SearchLibraryEffect(new Fixed(4), new CardTypePredicate(CardType.LAND),
                LibrarySearchDestination.REVEAL_ONLY, null, true).withoutShuffle());
        addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL), ChoosePlayerEffect.opponent()));
        addSpellEffect(ChooseCardEffect.announced(Subjects.revealedThisWay(), 2,
                        "two of the revealed cards to put into the graveyard; the rest go to the hand")
                .by(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoHandEffect(
                Subjects.except(Subjects.revealedThisWay(), Subjects.cardsThisWay(StepKind.CHOOSE))));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
