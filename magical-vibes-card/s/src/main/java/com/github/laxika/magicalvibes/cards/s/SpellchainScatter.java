package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.NotKicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DiscardSpecificCardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDMU", collectorNumber = "15")
public class SpellchainScatter extends Card {

    public SpellchainScatter() {
        addStaticEffect(new KickerEffect("{U}"));

        CardAnyOfPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));
        ConjureCardsEffect conjureDuplicate =
                ConjureCardsEffect.duplicateOf(Subjects.triggeringSpell(), ConjureDestination.intoHand());
        addSpellEffect(new ConditionalEffect(new Kicked(),
                RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                        instantOrSorcery, List.of(conjureDuplicate))));
        addSpellEffect(new ConditionalEffect(new NotKicked(),
                RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                        instantOrSorcery, List.of(conjureDuplicate,
                                RegisterDelayedStepTriggerEffect.aboutConjured(Triggers.endStep(ActivePlayer.YOU),
                                        DiscardSpecificCardEffect.of(Subjects.cardsThisWay(StepKind.CONJURE)))))));
    }
}
