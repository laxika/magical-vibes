package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTriggeringCreatureAndTrackWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "WHO", collectorNumber = "583")
public class GardensOfTranquilRepose extends Card {

    public GardensOfTranquilRepose() {
        addTrigger(Triggers.creatureDies(ObjectRelation.ANY), SequenceEffect.of(
                new ExileTriggeringCreatureAndTrackWithSourceEffect(),
                new ScryEffect(1, Subjects.controllerOf(Subjects.triggering()))));

        addTrigger(Triggers.chaosEnsues(), CreateTokenEffect.creature("Dalek", 3, 3, CardColor.BLACK, CardSubtype.DALEK)
                .withAmount(new Sum(new Fixed(1), new CardsExiledWithSource())).withTypes(CardType.ARTIFACT)
                .withKeywords(Keyword.MENACE));
    }
}
