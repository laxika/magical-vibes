package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;


@CardRegistration(set = "ISD", collectorNumber = "155")
@CardRegistration(set = "MM3", collectorNumber = "105")
@CardRegistration(set = "SLD", collectorNumber = "2303")
@CardRegistration(set = "SS3", collectorNumber = "4")
@CardRegistration(set = "TSR", collectorNumber = "350")
@CardRegistration(set = "SIS", collectorNumber = "43")
@CardRegistration(set = "40K", collectorNumber = "206")
@CardRegistration(set = "WHO", collectorNumber = "565")
@CardRegistration(set = "C16", collectorNumber = "131")
public class PastInFlames extends Card {

    public PastInFlames() {
        addSpellEffect(GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.cardsInYourGraveyard(CardPredicateUtils.instantOrSorcery())));
        addCastingOption(new FlashbackCast("{4}{R}"));
    }
}
