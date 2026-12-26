package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerExtraTurnEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.InitializeSourceIntensityEffect;
import com.github.laxika.magicalvibes.model.effect.IntensifyNamedCardsEffect;

@CardRegistration(set = "YBRO", collectorNumber = "5")
public class PieceItTogether extends Card {

    private static final String CARD_NAME = "Piece It Together";
    private static final Condition INTENSITY_FOUR = AmountComparison.exactly(new SourceIntensity(), 4);

    public PieceItTogether() {
        // Starting intensity 1.
        addSpellEffect(new InitializeSourceIntensityEffect(1));

        // Draw a card unless Piece It Together's intensity is exactly 4.
        addSpellEffect(new ConditionalEffect(new NotCondition(INTENSITY_FOUR), new DrawCardEffect()));

        // If Piece It Together's intensity is exactly 4, take an extra turn instead.
        addSpellEffect(new ConditionalEffect(INTENSITY_FOUR, new ControllerExtraTurnEffect(1)));

        // Cards you own named Piece It Together intensify by 1.
        addSpellEffect(new IntensifyNamedCardsEffect(CARD_NAME));
    }
}
