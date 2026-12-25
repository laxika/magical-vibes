package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ImprintFromTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayImprintedCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LRW", collectorNumber = "272")
@CardRegistration(set = "SLD", collectorNumber = "230")
@CardRegistration(set = "SLD", collectorNumber = "437")
@CardRegistration(set = "AA3", collectorNumber = "24")
public class ShelldockIsle extends Card {

    public ShelldockIsle() {
        // Hideaway 4 — when this enters, look at the top four cards, exile one face down, rest on bottom.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ImprintFromTopCardsEffect(4, true));
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
        // {U}, {T}: You may play the exiled card without paying its mana cost if a library has twenty or fewer cards in it.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{U}",
                List.of(new ConditionalEffect(Conditions.anyPlayer(Conditions.cardsInLibraryAtMost(20)),
                        new PlayImprintedCardWithoutPayingManaCostEffect())),
                "{U}, {T}: You may play the exiled card without paying its mana cost if a library has twenty or fewer cards in it."
        ));
        // {T}: Add {U}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLUE));
    }
}
