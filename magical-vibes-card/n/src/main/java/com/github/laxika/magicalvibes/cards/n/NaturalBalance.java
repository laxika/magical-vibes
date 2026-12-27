package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsPermanentPredicate;

@CardRegistration(set = "MIR", collectorNumber = "231")
public class NaturalBalance extends Card {

    public NaturalBalance() {
        // The two halves name disjoint players: one who kept five lands no longer controls four or fewer.
        PermanentIsLandPredicate land = new PermanentIsLandPredicate();
        PlayerSubject sixOrMore = Subjects.matching(Subjects.eachPlayer(),
                PlayerControlsPermanentPredicate.atLeast(6, land));
        PlayerSubject fourOrFewer = Subjects.matching(Subjects.eachPlayer(),
                PlayerControlsPermanentPredicate.atMost(4, land));
        addSpellEffect(ChoosePermanentsEffect.eachChooses(sixOrMore, 5, Subjects.allLands(), "five lands to keep"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.controlledBy(sixOrMore, land), Subjects.thisWay(StepKind.CHOOSE)), sixOrMore));
        addSpellEffect(new SearchLibraryEffect(
                new Sum(new Fixed(5), new Scaled(new PermanentCount(land, CountScope.CONTROLLER), -1)),
                CardPredicateUtils.basicLand(), LibrarySearchDestination.BATTLEFIELD)
                .searchedBy(fourOrFewer).mayChooseToSearch());
    }
}
