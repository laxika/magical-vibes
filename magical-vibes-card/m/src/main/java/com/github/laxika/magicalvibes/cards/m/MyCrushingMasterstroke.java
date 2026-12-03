package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetCombatRequirementThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;

@CardRegistration(set = "DSC", collectorNumber = "342")
public class MyCrushingMasterstroke extends Card {

    public MyCrushingMasterstroke() {
        PermanentPredicate opponentNonlandPermanent = new PermanentAllOfPredicate(List.of(
                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
        ));
        PermanentSubject gained = Subjects.thisWay(StepKind.GAIN_CONTROL);
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.narrowed(Subjects.allPermanents(), opponentNonlandPermanent),
                Duration.UNTIL_END_OF_TURN));
        addSpellEffect(new UntapPermanentsEffect(gained));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, gained));
        addSpellEffect(SetCombatRequirementThisTurnEffect.mustAttack(gained, Subjects.ownerOf(gained)));
    }
}
