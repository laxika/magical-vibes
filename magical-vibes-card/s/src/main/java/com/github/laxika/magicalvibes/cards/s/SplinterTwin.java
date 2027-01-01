package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "165")
@CardRegistration(set = "MM2", collectorNumber = "129")
public class SplinterTwin extends Card {

    public SplinterTwin() {
        target(TargetFilters.creature()).addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        true,
                        null,
                        List.of(CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                                .except(CopyExceptions.withKeywords(Keyword.HASTE)).exiledAtNextEndStep()),
                        "{T}: Create a token that's a copy of this creature, except it has haste. "
                                + "Exile that token at the beginning of the next end step."
                ),
                Subjects.attachedCreature()
        ));
    }
}
