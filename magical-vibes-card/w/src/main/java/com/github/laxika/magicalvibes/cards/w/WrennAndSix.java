package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSpellCastingAbilityToSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MH1", collectorNumber = "217")
@CardRegistration(set = "2X2", collectorNumber = "296")
@CardRegistration(set = "AA2", collectorNumber = "18")
public class WrennAndSix extends Card {

    public WrennAndSix() {
        // +1: Return up to one target land card from your graveyard to your hand.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new PutCardsIntoHandEffect(Subjects.upToOneTargetCard(
                        new CardTypePredicate(CardType.LAND),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "+1: Return up to one target land card from your graveyard to your hand."
        ));

        // −1: Wrenn and Six deals 1 damage to any target.
        addActivatedAbility(new ActivatedAbility(
                -1,
                List.of(DealDamageEffect.toAnyTarget(1)),
                "−1: Wrenn and Six deals 1 damage to any target."
        ));

        // −7: You get an emblem with "Instant and sorcery cards in your graveyard have retrace."
        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(new CreateEmblemEffect(
                        List.of(GrantSpellCastingAbilityToSpellsEffect.fromZone(
                                Keyword.RETRACE,
                                new CardAnyOfPredicate(List.of(
                                        new CardTypePredicate(CardType.INSTANT),
                                        new CardTypePredicate(CardType.SORCERY))),
                                Zone.GRAVEYARD)),
                        "Instant and sorcery cards in your graveyard have retrace.")),
                "−7: You get an emblem with \"Instant and sorcery cards in your graveyard have retrace.\""
        ));
    }
}
