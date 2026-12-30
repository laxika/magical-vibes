package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "229")
public class OrcusPrinceOfUndeath extends Card {

    public OrcusPrinceOfUndeath() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Each other creature gets -X/-X until end of turn. You lose X life",
                        List.of(
                                BoostEffect.allCreatures(
                                        new Scaled(new XValue(), -1),
                                        new Scaled(new XValue(), -1),
                                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())),
                                new LoseLifeEffect(new XValue(), Subjects.you()))),
                new ChooseOneEffect.ChooseOneOption(
                        "Return up to X target creature cards with total mana value X or less from your graveyard to the battlefield. They gain haste until end of turn",
                        List.of(new PutCardsOntoBattlefieldEffect(
                                        Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new XValue())
                                                .withTotalManaValueAtMost(new XValue())),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(),
                                        Duration.UNTIL_END_OF_TURN)))))));
    }
}
