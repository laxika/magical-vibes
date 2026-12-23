package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.cards.b.BottleGnomes;
import com.github.laxika.magicalvibes.cards.k.KnightOfDawn;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.l.LightningElemental;
import com.github.laxika.magicalvibes.cards.m.MycosynthLattice;
import com.github.laxika.magicalvibes.cards.p.PaintersServant;
import com.github.laxika.magicalvibes.cards.p.Progenitus;
import com.github.laxika.magicalvibes.cards.s.SeleniaDarkAngel;
import com.github.laxika.magicalvibes.cards.t.TheWaterCrystal;
import com.github.laxika.magicalvibes.cards.t.TrainedArmodon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Grindstone.class, BottleGnomes.class, KnightOfDawn.class, LightningElemental.class,
        SeleniaDarkAngel.class, TrainedArmodon.class, LeylineOfTheVoid.class, TheWaterCrystal.class,
        MycosynthLattice.class, PaintersServant.class, Progenitus.class,
        WheelOfSunAndMoon.class, Forest.class})
class GrindstoneTest extends BaseCardTest {

    @Test
    @CardUsed(MycosynthLattice.class)
    @DisplayName("Mycosynth Lattice makes matching printed colors colorless and prevents repetition")
    void doesNotRepeatWhenMilledCardsAreMadeColorless() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addToBattlefield(player1, new MycosynthLattice());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        Card first = new LightningElemental();
        Card second = new LightningElemental();
        Card survivor = new LightningElemental();
        harness.setLibrary(player2, List.of(first, second, survivor));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(survivor);
    }

    @Test
    @CardUsed(PaintersServant.class)
    @DisplayName("Painter's Servant gives colorless milled cards a shared color")
    void repeatsWithPaintersServant() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.setHand(player1, List.of(new PaintersServant()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLibrary(player2, List.of(
                new BottleGnomes(), new BottleGnomes(), new BottleGnomes()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed(Progenitus.class)
    @DisplayName("A revealed card shuffled into the library still contributes its color to repetition")
    void repeatsWhenProgenitusIsShuffledBack() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        Card progenitus = new Progenitus();
        Card first = new LightningElemental();
        Card second = new LightningElemental();
        harness.setLibrary(player2, List.of(progenitus, first, second));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(progenitus);
    }

    @Test
    @DisplayName("Repeats while each milled pair shares a color, stopping on the first mismatched pair")
    void repeatsWhilePairsShareAColor() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        Card survivor = new LightningElemental();
        harness.setLibrary(player2, List.of(
                new LightningElemental(), new LightningElemental(), new TrainedArmodon(),
                new BottleGnomes(), survivor));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(survivor);
    }

    @Test
    @DisplayName("A pair with no shared color mills only two cards")
    void mismatchedFirstPairStopsImmediately() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.setLibrary(player2, List.of(
                new LightningElemental(), new TrainedArmodon(), new LightningElemental(),
                new LightningElemental()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Two colorless cards do not share a color, so the process stops")
    void colorlessPairDoesNotRepeat() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.setLibrary(player2, List.of(
                new BottleGnomes(), new BottleGnomes(), new LightningElemental(),
                new LightningElemental()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A multicolored card shares any one color with its pair")
    void multicoloredCardSharesAnyColor() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.setLibrary(player2, List.of(
                new SeleniaDarkAngel(), new KnightOfDawn(), new TrainedArmodon(),
                new LightningElemental()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A one-card library mills that card and ends the process")
    void singleCardLibraryEndsProcess() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.setLibrary(player2, List.of(new LightningElemental()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can target yourself")
    void canTargetYourself() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLibrary(player1, List.of(
                new LightningElemental(), new LightningElemental(), new TrainedArmodon()));

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("An empty library ends the process without milling")
    void emptyLibraryEndsProcess() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLibrary(player2, List.of());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed(TheWaterCrystal.class)
    @DisplayName("A mill bonus still allows repetition when any two cards in the larger batch share a color")
    void repeatsAfterMillBonusAddsCards() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addToBattlefield(player1, new TheWaterCrystal());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLibrary(player2, List.of(
                new LightningElemental(), new LightningElemental(), new TrainedArmodon(),
                new BottleGnomes(), new BottleGnomes(), new BottleGnomes(),
                new BottleGnomes(), new BottleGnomes(), new BottleGnomes(),
                new BottleGnomes(), new BottleGnomes(), new BottleGnomes()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(12);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed(LeylineOfTheVoid.class)
    @DisplayName("Cards exiled by a replacement effect still count toward repetition")
    void repeatsWhenMilledCardsAreExiled() {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLibrary(player2, List.of(
                new LightningElemental(), new LightningElemental(), new BottleGnomes(),
                new BottleGnomes()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(4);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A mill that repeats forever because the same cards come back to the library is a draw")
    void endlessRepeatIsADraw() {
        activateAgainstWheel(List.of(new KnightOfDawn(), new KnightOfDawn()));

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("A repeat over cards put on the bottom of the library stops at two cards that share no color")
    void repeatOverBottomedCardsStopsAtCardsSharingNoColor() {
        activateAgainstWheel(List.of(new KnightOfDawn(), new KnightOfDawn(), new Forest(), new Forest()));

        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Knight of Dawn", "Knight of Dawn", "Forest", "Forest");
    }

    private void activateAgainstWheel(List<Card> library) {
        harness.addToBattlefield(player1, new Grindstone());
        harness.addToBattlefieldAndReturn(player1, new WheelOfSunAndMoon()).setAttachedTo(player2.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLibrary(player2, library);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
    }
}
