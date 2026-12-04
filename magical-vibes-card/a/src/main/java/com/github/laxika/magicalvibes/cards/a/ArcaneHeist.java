package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CipherEncodeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "OTC", collectorNumber = "13")
@CardRegistration(set = "OTC", collectorNumber = "49")
public class ArcaneHeist extends Card {

    public ArcaneHeist() {
        // Cast target instant or sorcery card from an opponent's graveyard without paying its mana cost.
        // If that spell would be put into their graveyard, exile it instead.
        addSpellEffect(CastCardEffect.of(Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(),
                        GraveyardSearchScope.OPPONENT_GRAVEYARD))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard());

        // Cipher
        addSpellEffect(new MayEffect(new CipherEncodeEffect(), "Encode this spell on a creature you control?"));
    }
}
