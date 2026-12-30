package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "192")
public class LoathsomeTroll extends Card {

    public LoathsomeTroll() {
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{G}",
                List.of(new RollD20Effect(
                        PutCardsIntoLibraryEffect.onTop(Subjects.sourceCard()),
                        new PutCardsIntoHandEffect(Subjects.sourceCard()),
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped())),
                "{3}{G}: Roll a d20. Activate only if this card is in your graveyard."
        ));
    }
}
