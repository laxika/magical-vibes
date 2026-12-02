package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import java.util.List;

import static com.github.laxika.magicalvibes.model.effect.Subjects.revealedThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayer;

@CardRegistration(set = "ORI", collectorNumber = "78")
public class TalentOfTheTelepath extends Card {

    public TalentOfTheTelepath() {
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));
        CastCardEffect castOne = CastCardEffect.of(revealedThisWay(instantOrSorcery)).withoutPayingItsManaCost();
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        ));
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(targetPlayer(), new Fixed(7)));
        addSpellEffect(castOne);
        // Spell mastery: "up to two" is a second offer, so the spells are cast in the order of the caster's choice
        // (CR 608.2g); the graveyard is checked as the spell resolves.
        addSpellEffect(new ConditionalEffect(new GraveyardCardThreshold(2, instantOrSorcery), castOne));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(revealedThisWay()));
    }
}
