package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "229")
public class GarrukVeiledButcher extends Card {

    public GarrukVeiledButcher() {
        // If a creature an opponent controls would die, exile it instead.
        addStaticEffect(new ExileOpponentCreaturesInsteadOfDyingEffect());

        // +2: Up to one target creature gets -4/-1 until your next turn.
        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(BoostEffect.target(-4, -1, Duration.UNTIL_YOUR_NEXT_TURN)),
                "+2: Up to one target creature gets -4/-1 until your next turn.",
                null, +2, null, null,
                List.<TargetFilter>of(TargetFilters.creature()),
                0, 1
        ));

        // −2: Each player sacrifices a creature of their choice. If you sacrificed a creature this way, create a
        // 4/4 green Beast creature token with trample.
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(
                        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()),
                        new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.SACRIFICE, PlayerRelation.SELF),
                                new CreateTokenEffect("Beast", 4, 4, CardColor.GREEN,
                                        List.of(CardSubtype.BEAST), Set.of(Keyword.TRAMPLE), Set.of()))),
                "-2: Each player sacrifices a creature of their choice. If you sacrificed a creature this way, "
                        + "create a 4/4 green Beast creature token with trample."
        ));

        // −3: Each opponent discards two cards. For each opponent who didn't discard two nonland cards this way,
        // you draw a card.
        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(
                        new DiscardEffect(2, Subjects.eachOpponent()),
                        new DrawCardEffect(new PlayerCount(Subjects.except(Subjects.eachOpponent(),
                                Subjects.playersThisWay(StepKind.DISCARD,
                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)), 2))))),
                "-3: Each opponent discards two cards. For each opponent who didn't discard two nonland cards "
                        + "this way, you draw a card."
        ));
    }
}
