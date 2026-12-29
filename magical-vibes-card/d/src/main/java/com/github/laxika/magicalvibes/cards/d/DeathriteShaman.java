package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "RTR", collectorNumber = "213")
@CardRegistration(set = "EMA", collectorNumber = "215")
@CardRegistration(set = "SLD", collectorNumber = "170")
@CardRegistration(set = "GK1", collectorNumber = "59")
@CardRegistration(set = "SLC", collectorNumber = "2012")
@CardRegistration(set = "EA3", collectorNumber = "15")
@CardRegistration(set = "RVR", collectorNumber = "175")
@CardRegistration(set = "MB2", collectorNumber = "81")
public class DeathriteShaman extends Card {

    public DeathriteShaman() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.LAND),
                                GraveyardSearchScope.ALL_GRAVEYARDS)),
                        new AwardAnyColorManaEffect()
                ),
                "{T}: Exile target land card from a graveyard. Add one mana of any color."
        ));

        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)
        ));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{B}",
                List.of(
                        ExileCardsEffect.cards(Subjects.targetCard(instantOrSorcery,
                                GraveyardSearchScope.ALL_GRAVEYARDS)),
                        new LoseLifeEffect(2, Subjects.eachOpponent())
                ),
                "{B}, {T}: Exile target instant or sorcery card from a graveyard. Each opponent loses 2 life."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{G}",
                List.of(
                        ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.ALL_GRAVEYARDS)),
                        new GainLifeEffect(2)
                ),
                "{G}, {T}: Exile target creature card from a graveyard. You gain 2 life."
        ));
    }
}
