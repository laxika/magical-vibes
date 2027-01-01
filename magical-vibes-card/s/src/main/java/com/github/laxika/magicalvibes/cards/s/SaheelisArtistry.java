package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "62")
@CardRegistration(set = "MOC", collectorNumber = "234")
@CardRegistration(set = "C18", collectorNumber = "100")
public class SaheelisArtistry extends Card {

    public SaheelisArtistry() {
        setAllowSharedTargets(true);

        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create a token that's a copy of target artifact",
                        CreateTokenCopyOfTargetPermanentEffect.ofTarget(),
                        TargetFilters.artifact()),
                new ChooseOneEffect.ChooseOneOption(
                        "Create a token that's a copy of target creature, except it's an artifact in addition to its other types",
                        CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                                .except(CopyExceptions.stillA(CardType.ARTIFACT)),
                        TargetFilters.creature())
        )));
    }
}
