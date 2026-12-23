package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.VoteResult;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.VoteEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;

@CardRegistration(set = "LTC", collectorNumber = "68")
@CardRegistration(set = "LTC", collectorNumber = "149")
@CardRegistration(set = "LTC", collectorNumber = "475")
public class SailIntoTheWest extends Card {

    public static final String RETURN = "Return";
    public static final String EMBARK = "Embark";

    public SailIntoTheWest() {
        addSpellEffect(VoteEffect.startingWithYou(RETURN, EMBARK));
        addSpellEffect(new ConditionalEffect(VoteResult.moreVotes(RETURN), SequenceEffect.of(
                ChooseCardEffect.upTo(Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), 2,
                        "cards to return to your hand").eachChooses(Subjects.eachPlayer()),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ExileSpellEffect())));
        addSpellEffect(new ConditionalEffect(VoteResult.moreVotesOrTied(EMBARK),
                EachPlayerMayEffect.of(
                        Subjects.matching(Subjects.eachPlayer(), new PlayerCanBeMadeToDiscardPredicate()),
                        "Discard your hand and draw seven cards?",
                        players -> SequenceEffect.oneAction(new DiscardHandEffect(players), new DrawCardEffect(7, players)))));
    }
}
