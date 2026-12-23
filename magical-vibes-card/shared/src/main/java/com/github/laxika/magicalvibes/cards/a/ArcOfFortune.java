package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;

/**
 * Arc of Fortune — the prepare spell of Variable Chaser // Arc of Fortune (FRA 47).
 * <p>
 * Sorcery: Each player may discard their hand and draw seven cards.
 * <p>
 * Not independently registered: its oracle data is registered for the class name "ArcOfFortune" when
 * Variable Chaser (FRA 47) loads (see {@code VariableChaserArcOfFortune#getBackFaceClassName}).
 */
public class ArcOfFortune extends Card {

    public ArcOfFortune() {
        addSpellEffect(EachPlayerMayEffect.of(
                Subjects.matching(Subjects.eachPlayer(), new PlayerCanBeMadeToDiscardPredicate()),
                "Discard your hand and draw seven cards?",
                players -> SequenceEffect.oneAction(new DiscardHandEffect(players), new DrawCardEffect(7, players))));
    }
}
