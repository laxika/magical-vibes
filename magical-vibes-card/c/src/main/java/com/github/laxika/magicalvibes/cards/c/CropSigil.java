package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "EMN", collectorNumber = "153")
public class CropSigil extends Card {

    public CropSigil() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MayEffect(new MillEffect(1, Subjects.you()), "Mill a card?"));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{G}",
                List.of(new SacrificeSelfCost(),
                        new PutCardsIntoHandEffect(Subjects.upToOneTargetGraveyardCardForEach(List.of(
                                        new CardTypePredicate(CardType.CREATURE), new CardTypePredicate(CardType.LAND)),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "{2}{G}, Sacrifice this enchantment: Return up to one target creature card and up to one target land card from your graveyard to your hand. "
                        + "Activate only if there are four or more card types among cards in your graveyard."
        ).withActivationCondition(Conditions.delirium(),
                "Activate only if there are four or more card types among cards in your graveyard."));
    }
}
