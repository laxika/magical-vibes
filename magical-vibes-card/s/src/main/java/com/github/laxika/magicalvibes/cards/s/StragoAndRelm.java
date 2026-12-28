package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordsToCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityToCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "59")
@CardRegistration(set = "FIC", collectorNumber = "155")
public class StragoAndRelm extends Card {

    private static final CardPredicate CREATURE = new CardTypePredicate(CardType.CREATURE);
    private static final CardPredicate INSTANT_SORCERY_OR_CREATURE = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY), CREATURE));

    public StragoAndRelm() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{R}",
                List.of(
                        new ExileCardsFromTopUntilEffect(Subjects.targetPlayer(),
                                INSTANT_SORCERY_OR_CREATURE).withSource(),
                        CastCardsWithoutPayingManaCostEffect.upTo(1,
                                        Subjects.cardsThisWay(StepKind.EXILE, INSTANT_SORCERY_OR_CREATURE))
                                .askedInSearchWindow("You may cast {card} without paying its mana cost."),
                        GrantKeywordsToCastSpellEffect.toSpellCastThisWay(Set.of(Keyword.HASTE),
                                Duration.PERMANENT, CREATURE),
                        GrantTriggeredAbilityToCastSpellEffect.toSpellCastThisWay(
                                new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY), new SacrificeSelfEffect()),
                                CREATURE)),
                "Sketch and Lore — {2}{R}, {T}: Target opponent exiles cards from the top of their library "
                        + "until they exile an instant, sorcery, or creature card. You may cast that card "
                        + "without paying its mana cost. If you cast a creature spell this way, it gains haste "
                        + "and \"At the beginning of the end step, sacrifice this creature.\" Activate only as a sorcery.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "You must target an opponent."),
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
