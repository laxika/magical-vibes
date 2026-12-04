package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1420")
@CardRegistration(set = "M21", collectorNumber = "332")
public class ChandraFlamesCatalyst extends Card {

    public ChandraFlamesCatalyst() {
        // +1: Chandra deals 3 damage to each opponent.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(DealDamageEffect.to(Subjects.eachOpponent(), 3)),
                "+1: Chandra deals 3 damage to each opponent."
        ));

        // −2: You may cast target red instant or sorcery card from your graveyard. If that
        // spell would be put into your graveyard, exile it instead.
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(CastCardEffect.of(Subjects.targetCard(
                                new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                        new CardColorPredicate(CardColor.RED))),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .exilingInsteadOfGraveyard()),
                "−2: You may cast target red instant or sorcery card from your graveyard. "
                        + "If that spell would be put into your graveyard, exile it instead."
        ));

        // −8: Discard your hand, then draw seven cards. Until end of turn, you may cast spells from
        // your hand without paying their mana costs.
        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(
                        new DiscardHandEffect(),
                        new DrawCardEffect(7),
                        GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                                new AlternativeCostForSpellsEffect("{0}", null, null, false, true))
                ),
                "−8: Discard your hand, then draw seven cards. Until end of turn, you may cast spells "
                        + "from your hand without paying their mana costs."
        ));
    }
}
