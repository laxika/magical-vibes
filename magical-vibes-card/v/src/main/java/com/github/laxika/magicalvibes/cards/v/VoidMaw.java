package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "74")
public class VoidMaw extends Card {

    public VoidMaw() {
        addStaticEffect(GraveyardExileReplacementEffect.permanents(new PermanentIsCreaturePredicate())
                .excludingSource().with(GraveyardExileReplacementEffect.Rider.EXILED_WITH_SOURCE));
        addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new PutCardExiledWithSourceIntoGraveyardCost(), BoostEffect.self(2, 2)),
                "Put a card exiled with Void Maw into its owner's graveyard: Void Maw gets +2/+2 until end of turn."));
    }
}
