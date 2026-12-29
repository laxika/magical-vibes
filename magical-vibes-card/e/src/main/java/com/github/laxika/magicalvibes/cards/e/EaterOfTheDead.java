package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "DRK", collectorNumber = "44")
@CardRegistration(set = "ME1", collectorNumber = "67")
@CardRegistration(set = "MB2", collectorNumber = "183")
public class EaterOfTheDead extends Card {

    public EaterOfTheDead() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{0}",
                List.of(new ConditionalEffect(
                        new SourceIsTapped(),
                        SequenceEffect.of(
                                ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                                        GraveyardSearchScope.ALL_GRAVEYARDS)),
                                new UntapPermanentsEffect(Subjects.source())))),
                "{0}: If this creature is tapped, exile target creature card from a graveyard and untap this creature."
        ));
    }
}
