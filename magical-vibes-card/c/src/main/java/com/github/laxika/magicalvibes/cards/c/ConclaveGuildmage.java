package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "162")
public class ConclaveGuildmage extends Card {

    public ConclaveGuildmage() {
        // {G}, {T}: Creatures you control gain trample until end of turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{G}",
                List.of(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.creaturesYouControl())),
                "{G}, {T}: Creatures you control gain trample until end of turn."
        ));

        // {5}{W}, {T}: Create a 2/2 green and white Elf Knight creature token with vigilance.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{5}{W}",
                List.of(CreateTokenEffect.creature("Elf Knight", 2, 2, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.ELF, CardSubtype.KNIGHT)
                        .withKeywords(Keyword.VIGILANCE)),
                "{5}{W}, {T}: Create a 2/2 green and white Elf Knight creature token with vigilance."
        ));
    }
}
