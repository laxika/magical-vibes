package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AFC", collectorNumber = "249")
@CardRegistration(set = "C20", collectorNumber = "289")
@CardRegistration(set = "MIC", collectorNumber = "176")
@CardRegistration(set = "C19", collectorNumber = "260")
@CardRegistration(set = "C18", collectorNumber = "266")
@CardRegistration(set = "PIP", collectorNumber = "272")
@CardRegistration(set = "PIP", collectorNumber = "800")
@CardRegistration(set = "BFZ", collectorNumber = "240")
public class MortuaryMire extends Card {

    public MortuaryMire() {
        addStaticEffect(new EntersTappedEffect());

        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLACK));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                "Put target creature card from your graveyard on top of your library?"));
    }
}
