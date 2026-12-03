package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MIC", collectorNumber = "19")
@CardRegistration(set = "MIC", collectorNumber = "57")
public class GhoulsNightOut extends Card {

    public GhoulsNightOut() {
        addSpellEffect(ChooseCardEffect.oneOf(
                Subjects.cardsInGraveyards(Subjects.eachPlayer(), new CardTypePredicate(CardType.CREATURE)),
                "a creature card").fromEachOwner());
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                .underControlOf(Subjects.you())
                .enteringWith(new GrantColorEffect(CardColor.BLACK, Subjects.target()),
                        new GrantSubtypeEffect(CardSubtype.ZOMBIE, Subjects.target()),
                        new GrantKeywordEffect(Keyword.DECAYED, Subjects.target(), Duration.PERMANENT)));
    }
}
