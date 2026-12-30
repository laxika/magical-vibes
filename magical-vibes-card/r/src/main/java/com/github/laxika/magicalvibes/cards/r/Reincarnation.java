package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ResolveEffectOnTargetDeathThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LEG", collectorNumber = "201")
@CardRegistration(set = "ME3", collectorNumber = "130")
@CardRegistration(set = "C13", collectorNumber = "166")
public class Reincarnation extends Card {

    public Reincarnation() {
        target(TargetFilters.creature()).addSpellEffect(new ResolveEffectOnTargetDeathThisTurnEffect(
                SequenceEffect.of(
                        ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.ownerOf(Subjects.triggeringCard()),
                                new CardTypePredicate(CardType.CREATURE)), "a creature card to return"),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .putByYouUnderControlOf(Subjects.ownerOf(Subjects.triggeringCard())))));
    }
}
