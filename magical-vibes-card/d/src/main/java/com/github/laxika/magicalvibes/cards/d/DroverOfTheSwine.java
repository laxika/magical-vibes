package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YWOE", collectorNumber = "17")
public class DroverOfTheSwine extends Card {

    private static final List<DraftFromSpellbookEffect.SpellbookCard> SPELLBOOK = List.of(
            new DraftFromSpellbookEffect.SpellbookCard("YWOE", "18"),
            new DraftFromSpellbookEffect.SpellbookCard("YWOE", "24"),
            new DraftFromSpellbookEffect.SpellbookCard("YWOE", "28"));

    public DroverOfTheSwine() {
        CardPredicate boarCreature = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardSubtypePredicate(CardSubtype.BOAR)));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(
                new ChooseOneEffect(List.of(
                        new ChooseOneEffect.ChooseOneOption(
                                "Conjure a card of your choice from the Three Pigs spellbook onto the battlefield",
                                DraftCardFromSpellbookEffect.conjureToBattlefield(SPELLBOOK)),
                        new ChooseOneEffect.ChooseOneOption(
                                "Return up to three target Boar creature cards with different names from your graveyard to the battlefield",
                                List.of(new PutCardsOntoBattlefieldEffect(
                                        Subjects.targetGraveyardCards(boarCreature,
                                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)
                                                .choosing(new Together.WithDifferentNames()))))
                ))));
    }
}
