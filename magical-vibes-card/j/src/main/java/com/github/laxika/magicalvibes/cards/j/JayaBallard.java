package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DOM", collectorNumber = "132")
@CardRegistration(set = "SLD", collectorNumber = "1062")
@CardRegistration(set = "C21", collectorNumber = "175")
public class JayaBallard extends Card {

    public JayaBallard() {
        // +1: Add {R}{R}{R}. Spend this mana only to cast instant or sorcery spells.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new AwardRestrictedManaEffect(ManaColor.RED, 3, new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY)))),
                "+1: Add {R}{R}{R}. Spend this mana only to cast instant or sorcery spells."
        ));

        // +1: Discard up to three cards, then draw that many cards.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(SequenceEffect.of(DiscardAnyNumberEffect.upTo(3), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)))),
                "+1: Discard up to three cards, then draw that many cards."
        ));

        // −8: You get an emblem with "You may cast instant and sorcery spells from your graveyard.
        // If a spell cast this way would be put into your graveyard, exile it instead."
        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(new CreateEmblemEffect(
                        List.of(new CastSpellsFromGraveyardEffect(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY)))).exilingSpellsCastThisWay()),
                        "You may cast instant and sorcery spells from your graveyard. If a spell "
                                + "cast this way would be put into your graveyard, exile it instead.")),
                "\u22128: You get an emblem with \"You may cast instant and sorcery spells from your graveyard. If a spell cast this way would be put into your graveyard, exile it instead.\""
        ));
    }
}
