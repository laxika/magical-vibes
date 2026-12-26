package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "24")
@CardRegistration(set = "MMA", collectorNumber = "31")
@CardRegistration(set = "2XM", collectorNumber = "32")
@CardRegistration(set = "LTC", collectorNumber = "521")
public class StonehewerGiant extends Card {

    public StonehewerGiant() {
        // {1}{W}, {T}: Search your library for an Equipment card, put it onto the battlefield,
        // attach it to a creature you control, then shuffle.
        addActivatedAbility(new ActivatedAbility(
                true,       // requires tap
                "{1}{W}",
                List.of(new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.EQUIPMENT),
                                LibrarySearchDestination.KEEP_IN_LIBRARY, null, false),
                        new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay()),
                        ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                                "a creature you control to attach the Equipment to")
                                .thatCanHost(Subjects.returnedThisResolution()),
                        new AttachSourceEquipmentToTargetCreatureEffect(
                                Subjects.returnedThisResolution(), Subjects.thisWay(StepKind.CHOOSE)),
                        new ShuffleLibraryEffect(false)),
                "{1}{W}, {T}: Search your library for an Equipment card, put it onto the battlefield, attach it to a creature you control, then shuffle."
        ));
    }
}
