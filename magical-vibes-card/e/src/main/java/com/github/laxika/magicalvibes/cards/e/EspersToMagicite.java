package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardThisWayPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Map;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "43")
@CardRegistration(set = "FIC", collectorNumber = "114")
public class EspersToMagicite extends Card {

    public EspersToMagicite() {
        CreateTokenCopyOfTargetPermanentEffect artifactOnly = new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(CardType.ARTIFACT), null, null, Map.of()).withReplacedCardTypes();
        addSpellEffect(new ExileCardsEffect(GraveyardExileScope.ALL_OPPONENTS));
        addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.EXILE), QueueReflexiveAbilityEffect.of(
                CreateTokenCopyOfCardEffect.of(Subjects.targetExiledCard(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE), new CardThisWayPredicate(StepKind.EXILE)))),
                        artifactOnly),
                true)));
    }
}
