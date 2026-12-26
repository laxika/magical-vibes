package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "SHM", collectorNumber = "199")
@CardRegistration(set = "DDK", collectorNumber = "71")
@CardRegistration(set = "EMA", collectorNumber = "217")
@CardRegistration(set = "MM3", collectorNumber = "213")
@CardRegistration(set = "ARC", collectorNumber = "96")
public class TorrentOfSouls extends Card {

    public TorrentOfSouls() {
        // Return up to one target creature card from your graveyard to the battlefield
        // if {B} was spent to cast this spell.
        target(new GraveyardCardPredicateTargetFilter(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1)
                .addSpellEffect(new ConditionalEffect(
                Conditions.spentToCast(ManaColor.BLACK),
                ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .filter(new CardTypePredicate(CardType.CREATURE))
                        .targetGraveyard(true)
                        .upTo(true)
                        .build()));

        // Creatures target player controls get +2/+0 and gain haste until end of turn
        // if {R} was spent to cast this spell.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"))
                .addSpellEffect(new ConditionalEffect(
                        Conditions.spentToCast(ManaColor.RED),
                        BoostEffect.creaturesTargetPlayerControls(2, 0)))
                .addSpellEffect(new ConditionalEffect(
                        Conditions.spentToCast(ManaColor.RED),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesTargetPlayerControls())));
    }
}
