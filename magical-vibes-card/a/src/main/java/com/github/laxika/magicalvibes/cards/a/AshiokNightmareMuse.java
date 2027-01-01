package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "208")
@CardRegistration(set = "THB", collectorNumber = "256")
public class AshiokNightmareMuse extends Card {

    public AshiokNightmareMuse() {
        CardEffect nightmareTrigger =
                ExileTopCardOfOwnLibraryEffect.of(Subjects.eachOpponent(), 2);
        CreateTokenEffect nightmareToken =
                CreateTokenEffect.creature("Nightmare", 2, 3, List.of(CardColor.BLUE, CardColor.BLACK),
                        CardSubtype.NIGHTMARE)
                        .withAbilities(List.of(
                        new TriggeredAbility(Triggers.attacks(), nightmareTrigger),
                        new TriggeredAbility(Triggers.blocks(), TriggerOptions.ONE_OR_MORE, nightmareTrigger)));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(nightmareToken),
                "+1: Create a 2/3 blue and black Nightmare creature token."));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(ReturnToHandEffect.target(),
                        ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.ownerOf(Subjects.target()), null), 1, "a card to exile from your hand")
                        .by(Subjects.ownerOf(Subjects.target())),
                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE))),
                "\u22123: Return target nonland permanent to its owner's hand, then that player exiles a card from their hand.",
                TargetFilters.nonlandPermanent()));

        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(CastCardsWithoutPayingManaCostEffect.upTo(3, Subjects.faceUpExiledCards(Subjects.eachOpponent(), null))),
                "\u22127: You may cast up to three spells from among face-up cards your opponents own from exile without paying their mana costs."));
    }
}
