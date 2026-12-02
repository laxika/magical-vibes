package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;

@CardRegistration(set = "OPC2", collectorNumber = "18")
@CardRegistration(set = "OPCA", collectorNumber = "34")
@CardRegistration(set = "MOC", collectorNumber = "145")
public class GroveOfTheDreampods extends Card {

    public GroveOfTheDreampods() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        CardEffect revealCreature = SequenceEffect.of(
                new RevealCardsFromTopUntilEffect(creatureCard),
                new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(creatureCard)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.restRevealedThisWay(creatureCard)));
        addTrigger(Triggers.planeswalkToThis(), revealCreature);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), revealCreature);

        addTrigger(Triggers.chaosEnsues(), ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(new CardTypePredicate(CardType.CREATURE))
                .targetGraveyard(true)
                .build());
    }
}
