package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;


@CardRegistration(set = "ODY", collectorNumber = "216")
@CardRegistration(set = "DDK", collectorNumber = "63")
public class Recoup extends Card {

    public Recoup() {
        addSpellEffect(GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.targetCard(
                        new CardTypePredicate(CardType.SORCERY), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addCastingOption(new FlashbackCast("{3}{R}"));
    }
}
