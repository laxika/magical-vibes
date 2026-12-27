package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "C14", collectorNumber = "24")
@CardRegistration(set = "C21", collectorNumber = "146")
public class InfernalOffering extends Card {

    public InfernalOffering() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(),
                Subjects.allOf(Subjects.you(), Subjects.playersThisWay(StepKind.CHOOSE))));
        addSpellEffect(new DrawCardEffect(2, Subjects.playersThisWay(StepKind.SACRIFICE)));
        addSpellEffect(ChoosePlayerEffect.opponent());
        // "Return a creature card ..., then that player returns one": your card is chosen and returned first. The
        // opponent is "that player" of the run, as your choice of a card is the choose step after theirs.
        addSpellEffect(RepeatEffect.forEachPlayer(Subjects.playersThisWay(StepKind.CHOOSE), SequenceEffect.of(
                PutCardsOntoBattlefieldEffect.fromYourGraveyard(new Fixed(1), creatureCard, "a creature card"),
                PutCardsOntoBattlefieldEffect.fromGraveyardsOf(Subjects.triggeringPlayer(), 1, creatureCard,
                        "a creature card"))));
    }
}
