package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongControlled;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "TDC", collectorNumber = "24")
@CardRegistration(set = "TDC", collectorNumber = "64")
public class WillOfTheTemur extends Card {

    public WillOfTheTemur() {
        var anyPlayer = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player.");

        addSpellEffect(ChooseOneEffect.oneOrMoreWhen(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create a token that's a copy of target permanent, except it's a 4/4 Dragon creature with flying in addition to its other types",
                        CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                                .except(CopyExceptions.stillA(CardType.CREATURE).alsoWithSubtypes(CardSubtype.DRAGON)
                                .alsoWithBasePowerToughness(4, 4).alsoWithKeywords(Keyword.FLYING)),
                        TargetFilters.permanent()),
                new ChooseOneEffect.ChooseOneOption(
                        "Target player draws cards equal to the greatest mana value among permanents you control",
                        new DrawCardEffect(new GreatestManaValueAmongControlled(new PermanentTruePredicate()), Subjects.targetPlayer()),
                        anyPlayer)
        ), new ControlledCommanderAsCast()));
    }
}
