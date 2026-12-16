package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.d.DanithaCapashenParagon;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GrunnTheLonelyKing;
import com.github.laxika.magicalvibes.cards.j.JayaBallard;
import com.github.laxika.magicalvibes.cards.j.JhoiraWeatherlightCaptain;
import com.github.laxika.magicalvibes.cards.k.KeeperOfTheCrown;
import com.github.laxika.magicalvibes.cards.o.OathOfTeferi;
import com.github.laxika.magicalvibes.cards.t.TraxosScourgeOfKroog;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MoxAmber.class, ChandraNalaar.class, DanithaCapashenParagon.class,
        GrizzlyBears.class, GrunnTheLonelyKing.class, JayaBallard.class,
        JhoiraWeatherlightCaptain.class, KeeperOfTheCrown.class, OathOfTeferi.class, TraxosScourgeOfKroog.class})
class MoxAmberTest extends BaseCardTest {

    @Test
    @DisplayName("Produces no mana when no legendary creatures or planeswalkers are controlled")
    void producesNoManaWithoutLegendaries() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new GrizzlyBears());

        int whiteBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE);
        int greenBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN);

        harness.activateAbility(player1, 0, null, null);

        // No legendary creatures or planeswalkers — no mana produced, no color choice
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(whiteBefore);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(greenBefore);
    }

    @Test
    @DisplayName("Auto-adds mana when only one color is available from a single legendary creature")
    void autoAddsManaWithSingleColor() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new DanithaCapashenParagon());

        int whiteBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE);

        harness.activateAbility(player1, 0, null, null);

        // Only white legendary creature — auto-adds white mana, no choice needed
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(whiteBefore + 1);
    }

    @Test
    @DisplayName("Prompts for color choice when multiple colors are available")
    void promptsForChoiceWithMultipleColors() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new DanithaCapashenParagon()); // white
        harness.addToBattlefield(player1, new GrunnTheLonelyKing()); // green

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Choosing a color from available legendary colors adds the correct mana")
    void choosingColorAddsMana() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new DanithaCapashenParagon()); // white
        harness.addToBattlefield(player1, new GrunnTheLonelyKing()); // green

        harness.activateAbility(player1, 0, null, null);

        int greenBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN);

        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(greenBefore + 1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The chosen color is mana from a legendary source and pays a legendary mana symbol")
    void chosenColorIsLegendaryMana() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new DanithaCapashenParagon()); // white
        harness.addToBattlefield(player1, new GrunnTheLonelyKing()); // green
        harness.setHand(player1, List.of(new KeeperOfTheCrown()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).getSourceMana(ManaSourceTrait.LEGENDARY, ManaColor.GREEN))
                .isEqualTo(1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Keeper of the Crown");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Planeswalkers provide their colors for mana production")
    void planeswalkerProvidesColors() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new ChandraNalaar()); // red planeswalker

        int redBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.RED);

        harness.activateAbility(player1, 0, null, null);

        // Only red planeswalker — auto-adds red mana
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(redBefore + 1);
    }

    @Test
    @DisplayName("Non-legendary creatures do not contribute colors")
    void nonLegendaryCreatureDoesNotContribute() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new GrizzlyBears()); // non-legendary green creature

        harness.activateAbility(player1, 0, null, null);

        // Non-legendary creature should not count — no mana produced
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cannot activate when already tapped")
    void cannotActivateWhileTapped() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new DanithaCapashenParagon());

        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Opponent's legendary creatures do not contribute colors")
    void opponentLegendariesDoNotContribute() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player2, new DanithaCapashenParagon()); // opponent's legendary

        harness.activateAbility(player1, 0, null, null);

        // Opponent's legendary creature should not count
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(0);
    }
    @Test
    @DisplayName("A nonlegendary planeswalker does not contribute its color")
    void nonlegendaryPlaneswalkerDoesNotContribute() {
        Permanent mox = harness.addToBattlefieldAndReturn(player1, new MoxAmber());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player1, new JayaBallard());
        // Model a planeswalker that has lost legendary status, as with a nonlegendary copy.
        PermanentGrants.supertype(gd, planeswalker, CardSupertype.LEGENDARY, false);

        harness.activateAbility(player1, 0, null, null);

        assertThat(mox.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        for (ManaColor color : ManaColor.values()) {
            assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isZero();
        }
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A multicolored legendary creature offers its colors but produces only one mana")
    void multicoloredLegendaryCreatureProducesOneChosenMana() {
        Permanent mox = harness.addToBattlefieldAndReturn(player1, new MoxAmber());
        harness.addToBattlefield(player1, new JhoiraWeatherlightCaptain());

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("BLUE", "RED");
        harness.handleListChoice(player1, "BLUE");

        assertThat(mox.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        for (ManaColor color : ManaColor.values()) {
            assertThat(gd.playerManaPools.get(player1.getId()).get(color))
                    .isEqualTo(color == ManaColor.BLUE ? 1 : 0);
        }
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A colorless legendary creature produces no mana, including no colorless mana")
    void colorlessLegendaryCreatureProducesNoMana() {
        Permanent mox = harness.addToBattlefieldAndReturn(player1, new MoxAmber());
        harness.addToBattlefield(player1, new TraxosScourgeOfKroog());

        harness.activateAbility(player1, 0, null, null);

        assertThat(mox.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        for (ManaColor color : ManaColor.values()) {
            assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isZero();
        }
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A colored legendary enchantment does not contribute colors")
    void legendaryEnchantmentDoesNotContribute() {
        harness.addToBattlefield(player1, new MoxAmber());
        harness.addToBattlefield(player1, new OathOfTeferi());

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isNull();
        for (ManaColor color : ManaColor.values()) {
            assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isZero();
        }
    }
}
