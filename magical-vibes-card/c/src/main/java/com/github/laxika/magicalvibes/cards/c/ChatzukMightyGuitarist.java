package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.amount.PermanentSubjectCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerMultiplicity;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MB2", collectorNumber = "354")
@CardRegistration(set = "MB2", collectorNumber = "590")
public class ChatzukMightyGuitarist extends Card {

    /* The MB2 playtest printing is absent from the public oracle feeds. */
    static {
        Card.registerOracle("ChatzukMightyGuitarist", new OracleData(
                "Chatzuk, Mighty Guitarist",
                CardType.CREATURE,
                Set.of(),
                "{1}{G}{W}",
                CardColor.WHITE,
                List.of(CardColor.WHITE, CardColor.GREEN),
                List.of(CardColor.WHITE, CardColor.GREEN),
                Set.of(CardSupertype.LEGENDARY),
                List.of(CardSubtype.HUMAN, CardSubtype.BARD),
                "Banding (Just ask around until you find someone who knows.)\n"
                        + "Creature spells you cast with banding cost {2} less to cast.\n"
                        + "Whenever two or more creatures you control attack in a band, each creature in that band gets +1/+1 until end of turn for each creature in that band.",
                2,
                2,
                Set.of(Keyword.BANDING),
                null,
                null,
                null));
    }

    public ChatzukMightyGuitarist() {
        addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardKeywordPredicate(Keyword.BANDING))),
                2,
                CostModificationScope.SELF));
        // The band is the attackers the trigger recorded; one removed from combat left it (CR 702.22f).
        PermanentSubject band = Subjects.triggeringAttackers(new PermanentIsAttackingPredicate());
        PermanentSubjectCount bandSize = new PermanentSubjectCount(band);
        addTrigger(Triggers.youAttack(), TriggerOptions.DEFAULT.withMultiplicity(TriggerMultiplicity.EACH_BAND),
                BoostEffect.each(band, bandSize, bandSize));
    }
}
