package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "246")
public class CeaseDesist extends Card {

    public CeaseDesist() {
        TargetFilter anyPlayer = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player.");

        CardEffect exile = ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard());
        CardEffect gainLife = new GainLifeEffect(new Fixed(2), Subjects.targetPlayerDeclaredElsewhere());
        CardEffect draw = new DrawCardEffect(1, Subjects.targetPlayer());
        List<CardEffect> cease = List.of(exile, gainLife, draw);
        CardEffect desist = DestroyTargetPermanentEffect.all(new PermanentAnyOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentIsEnchantmentPredicate())));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Cease — Exile up to two target cards from a single graveyard. Target player gains 2 life and draws a card",
                        cease,
                        anyPlayer
                ).withManaCost("{1}{B/G}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Desist — Destroy all artifacts and enchantments",
                        desist
                ).withManaCost("{4}{G/W}{G/W}")
        )));
    }
}
