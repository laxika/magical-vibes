package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CopyThisSpellForControllerEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;

@CardRegistration(set = "DMR", collectorNumber = "27")
@CardRegistration(set = "SOC", collectorNumber = "170")
@CardRegistration(set = "CMM", collectorNumber = "55")
@CardRegistration(set = "CMM", collectorNumber = "472")
@CardRegistration(set = "MKC", collectorNumber = "83")
@CardRegistration(set = "OTC", collectorNumber = "86")
@CardRegistration(set = "C19", collectorNumber = "5")
public class SevinnesReclamation extends Card {

    public SevinnesReclamation() {
        CardPredicate permanentCard = new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                new CardMaxManaValuePredicate(3)));

        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(permanentCard));
        addSpellEffect(new ConditionalEffect(
                new CastFromZone(Zone.GRAVEYARD),
                new MayEffect(new CopyThisSpellForControllerEffect(),
                        "Copy Sevinne's Reclamation?")));
        addCastingOption(new FlashbackCast("{4}{W}"));
    }
}
