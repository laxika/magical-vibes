package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "66")
public class CallousBloodmage extends Card {

    public CallousBloodmage() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 1/1 black and green Pest creature token with \"When this token dies, you gain 1 life.\"",
                        pestToken()),
                new ChooseOneEffect.ChooseOneOption(
                        "You draw a card and you lose 1 life",
                        List.of(new DrawCardEffect(1), new LoseLifeEffect(1))),
                new ChooseOneEffect.ChooseOneOption(
                        "Exile target player's graveyard",
                        new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE))
        ))));
    }

    private static CreateTokenEffect pestToken() {
        return CreateTokenEffect.creature("Pest", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN), CardSubtype.PEST)
                .withAbilities(List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new GainLifeEffect(1))));
    }
}
