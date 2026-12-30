package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Liliana, Defiant Necromancer — back face of Liliana, Heretical Healer.
 * Legendary Planeswalker — Liliana (Black).
 */
public class LilianaDefiantNecromancer extends Card {

    public LilianaDefiantNecromancer() {
        // +2: Each player discards a card.
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(new DiscardEffect(1, Subjects.eachPlayer(), false)),
                "+2: Each player discards a card."
        ));

        // −X: Return target nonlegendary creature card with mana value X from your graveyard to the
        // battlefield. X is the loyalty paid, and it also narrows the legal graveyard targets.
        addActivatedAbility(ActivatedAbility.variableLoyaltyAbility(
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardNotPredicate(new CardSupertypePredicate(CardSupertype.LEGENDARY)),
                        new CardManaValueEqualsXPredicate())))),
                "-X: Return target nonlegendary creature card with mana value X from your graveyard "
                        + "to the battlefield.",
                null
        ));

        // −8: You get an emblem with "Whenever a creature dies, return it to the battlefield under
        // your control at the beginning of the next end step."
        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.creatureDies(ObjectRelation.ANY),
                                RegisterDelayedStepTriggerEffect.aboutCardAtNext(
                        Triggers.endStep(ActivePlayer.ANY), Subjects.triggeringCards(), new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()))),
                        "Whenever a creature dies, return it to the battlefield under your control at "
                                + "the beginning of the next end step.")),
                "-8: You get an emblem with \"Whenever a creature dies, return it to the battlefield "
                        + "under your control at the beginning of the next end step.\""
        ));
    }
}
