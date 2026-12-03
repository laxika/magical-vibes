package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "NCC", collectorNumber = "18")
@CardRegistration(set = "NCC", collectorNumber = "119")
@CardRegistration(set = "SLD", collectorNumber = "2379")
public class MasterOfCeremonies extends Card {

    static final String MONEY = "Money";
    static final String FRIENDS = "Friends";
    static final String SECRETS = "Secrets";

    public MasterOfCeremonies() {
        PlayerSubject money = Subjects.playersWhoChose(MONEY);
        PlayerSubject friends = Subjects.playersWhoChose(FRIENDS);
        PlayerSubject secrets = Subjects.playersWhoChose(SECRETS);
        CreateTokenEffect citizen = new CreateTokenEffect(1, "Citizen", 1, 1, CardColor.GREEN,
                Set.of(CardColor.GREEN, CardColor.WHITE), List.of(CardSubtype.CITIZEN));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                ChooseOptionEffect.each(Subjects.eachOpponent(), MONEY, FRIENDS, SECRETS),
                CreateTokenEffect.ofTreasureToken(new PlayerCount(money)),
                CreateTokenEffect.ofTreasureToken(1).forController(money),
                citizen.withAmount(new PlayerCount(friends)),
                citizen.forController(friends),
                new DrawCardEffect(new PlayerCount(secrets)),
                new DrawCardEffect(1, secrets));
    }
}
