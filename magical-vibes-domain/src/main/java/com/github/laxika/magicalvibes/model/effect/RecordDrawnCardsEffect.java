package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.DrawnThisWay;

import java.util.List;

/**
 * Engine-built, the step behind a {@link DrawCardEffect} whose draws wait for an answer: records the cards each player
 * has drawn since {@code before} as the DRAW step, so what follows ("reveal it", "that card's mana value") reads the
 * cards drawn after the answer too (CR 608.2c).
 */
public record RecordDrawnCardsEffect(List<DrawnThisWay> before) implements CardEffect {

    public RecordDrawnCardsEffect {
        before = List.copyOf(before);
    }
}
