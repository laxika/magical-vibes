package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "TMP", collectorNumber = "30")
@CardRegistration(set = "TPR", collectorNumber = "19")
public class MountedArchers extends Card {

    public MountedArchers() {
        addActivatedAbility(new ActivatedAbility(false, "{W}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new GrantAdditionalBlockEffect(1), Subjects.source())),
                "{W}: Mounted Archers can block an additional creature this turn."));
    }
}
