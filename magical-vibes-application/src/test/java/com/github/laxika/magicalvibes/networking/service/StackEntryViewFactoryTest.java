package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.cards.b.BelovedBeggar;
import com.github.laxika.magicalvibes.cards.b.BlexVexingPest;
import com.github.laxika.magicalvibes.cards.b.BruceBanner;
import com.github.laxika.magicalvibes.cards.g.GenerousSoul;
import com.github.laxika.magicalvibes.cards.s.SearchForBlex;
import com.github.laxika.magicalvibes.cards.t.TheIncredibleHulk;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BruceBanner.class, TheIncredibleHulk.class, BlexVexingPest.class, SearchForBlex.class,
        BelovedBeggar.class, GenerousSoul.class})
class StackEntryViewFactoryTest extends BaseCardTest {

    private final StackEntryViewFactory factory = new StackEntryViewFactory(new CardViewFactory());

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("A modal double-faced card's back-face creature spell shows its back face")
    void backFacePermanentSpellShowsItsBackFace() {
        harness.setHand(player1, List.of(new BruceBanner()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, 1);

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("The Incredible Hulk");
        assertThat(card.backFaceUp()).isTrue();
    }

    @Test
    @DisplayName("A modal double-faced card's front-face spell shows its front face")
    void frontFaceSpellShowsItsFrontFace() {
        harness.setHand(player1, List.of(new BruceBanner()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0, 0);

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("Bruce Banner");
        assertThat(card.backFaceUp()).isFalse();
    }

    @Test
    @DisplayName("A modal double-faced card's back-face sorcery spell shows its back face")
    void backFaceSorcerySpellShowsItsBackFace() {
        harness.setHand(player1, List.of(new BlexVexingPest()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorcery(player1, 0, 1, List.of());

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("Search for Blex");
        assertThat(card.backFaceUp()).isTrue();
    }

    @Test
    @DisplayName("A spell cast with disturb shows its back face")
    void disturbSpellShowsItsBackFace() {
        harness.setGraveyard(player1, List.of(new BelovedBeggar()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castFlashback(player1, 0);

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("Generous Soul");
        assertThat(card.backFaceUp()).isTrue();
    }

    private CardView stackCardView() {
        return factory.create(gd.stack.getLast()).card();
    }
}
