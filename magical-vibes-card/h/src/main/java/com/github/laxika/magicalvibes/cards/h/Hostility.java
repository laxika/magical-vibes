package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleSelfFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LRW", collectorNumber = "176")
@CardRegistration(set = "DD2", collectorNumber = "48")
@CardRegistration(set = "JVC", collectorNumber = "48")
@CardRegistration(set = "C15", collectorNumber = "158")
@CardRegistration(set = "CM2", collectorNumber = "105")
public class Hostility extends Card {

    public Hostility() {
        // Haste is auto-loaded from Scryfall.
        // "If a spell you control would deal damage to an opponent, prevent that damage. Create a 3/1 red
        // Elemental Shaman creature token with haste for each 1 damage prevented this way."
        addStaticEffect(PreventDamageEffect.to(Subjects.eachOpponent()).fromSpells().fromSourcesYouControl().andThen(
                new CreateTokenEffect(1, "Elemental Shaman", 3, 1, CardColor.RED,
                        List.of(CardSubtype.ELEMENTAL, CardSubtype.SHAMAN), Set.of(Keyword.HASTE), Set.of())
                        .withAmount(new EventValue())));

        // "When Hostility is put into a graveyard from anywhere, shuffle it into its owner's library."
        addTrigger(Triggers.putIntoGraveyardFromAnywhere(ObjectRelation.THIS), new ShuffleSelfFromGraveyardIntoLibraryEffect());
    }
}
