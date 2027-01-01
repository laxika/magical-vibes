package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MB1", collectorNumber = "75")
public class GeneratedHorizons extends Card {

    public GeneratedHorizons() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                CreateTokenEffect.noncreature(CardType.LAND, "Forest", CardSubtype.FOREST)
                        .withActivatedAbilities(List.of(ManaAbilities.tapFor(ManaColor.GREEN))));
    }
}
