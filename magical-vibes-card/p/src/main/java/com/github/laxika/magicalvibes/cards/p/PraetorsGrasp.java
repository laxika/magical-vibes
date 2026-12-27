package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "NPH", collectorNumber = "71")
@CardRegistration(set = "SLD", collectorNumber = "1023")
@CardRegistration(set = "SLD", collectorNumber = "1861")
public class PraetorsGrasp extends Card {

    public PraetorsGrasp() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        ))
                .addSpellEffect(new SearchTargetLibraryEffect(1, null, LibrarySearchDestination.KEEP_IN_LIBRARY, false))
                .addSpellEffect(ExileCardsEffect.cards(Subjects.foundThisWay())
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK))
                .addSpellEffect(new ShuffleLibraryEffect(Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
