package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DGM", collectorNumber = "126")
@CardRegistration(set = "PIO", collectorNumber = "387")
public class DownDirty extends Card {

    public DownDirty() {
        TargetFilter player = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player");

        CardEffect down = new DiscardEffect(2, Subjects.targetPlayer());
        CardEffect dirty = PutCardsIntoHandEffect.targetFromYourGraveyard(null);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Down — Target player discards two cards", down, player
                ).withManaCost("{3}{B}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Dirty — Return target card from your graveyard to your hand", dirty
                ).withManaCost("{2}{G}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Fuse — Down and then Dirty",
                        List.of(down, dirty),
                        List.of(player)
                ).withManaCost("{5}{B}{G}").onlyFromHand()
        )));
    }
}
