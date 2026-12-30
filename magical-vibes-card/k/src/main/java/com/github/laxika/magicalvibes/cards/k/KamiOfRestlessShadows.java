package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NEO", collectorNumber = "104")
public class KamiOfRestlessShadows extends Card {

    public KamiOfRestlessShadows() {
        CardAnyOfPredicate ninjaOrRogue = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.NINJA),
                new CardSubtypePredicate(CardSubtype.ROGUE)));
        CardAllOfPredicate ninjaOrRogueCreature = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE), ninjaOrRogue));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return up to one target Ninja or Rogue creature card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.upToOneTargetCard(
                                ninjaOrRogueCreature,
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                new ChooseOneEffect.ChooseOneOption(
                        "Put target creature card from your graveyard on top of your library",
                        PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                                new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)))
        ))));
    }
}
