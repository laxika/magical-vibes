package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LurrusOfTheDreamDen;
import com.github.laxika.magicalvibes.cards.p.PawpatchRecruit;
import com.github.laxika.magicalvibes.cards.v.VizierOfTheMenagerie;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ZinniaValleysVoice.class, LlanowarElves.class, GrizzlyBears.class, PawpatchRecruit.class,
        VizierOfTheMenagerie.class, LurrusOfTheDreamDen.class})
class ZinniaValleysVoiceTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +1/+0 for each other creature you control with base power 1")
    void getsPlusOnePowerForEachOtherControlledCreatureWithBasePowerOne() {
        Permanent zinnia = harness.addToBattlefieldAndReturn(player1, new ZinniaValleysVoice());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new LlanowarElves());

        assertThat(gqs.getEffectivePower(gd, zinnia)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, zinnia)).isEqualTo(3);
    }

    @Test
    @DisplayName("A creature spell cast from hand with the granted offspring paid makes a 1/1 token copy")
    void grantsOffspringToCreatureSpells() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{2}"));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(tokens()).singleElement().satisfies(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        });
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The granted offspring is optional: unpaid, no token is made")
    void unpaidGrantedOffspringMakesNoToken() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(tokens()).isEmpty();
    }

    @Test
    @DisplayName("A creature with printed offspring cast with both offspring costs paid makes two token copies")
    void printedAndGrantedOffspringBothPaidMakeTwoTokens() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.setHand(player1, List.of(new PawpatchRecruit()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castKickedCreatureWithRepeatedCosts(player1, 0, null, List.of("{2}"));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Pawpatch Recruit");
        assertThat(tokens()).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Paying only the printed offspring of a creature with printed offspring makes one token copy")
    void onlyPrintedOffspringPaidMakesOneToken() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.setHand(player1, List.of(new PawpatchRecruit()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        resolveAllTriggers();

        assertThat(tokens()).hasSize(1);
    }

    @Test
    @DisplayName("Paying only the granted offspring of a creature with printed offspring makes one token copy")
    void onlyGrantedOffspringPaidMakesOneToken() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.setHand(player1, List.of(new PawpatchRecruit()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{2}"));
        resolveAllTriggers();

        assertThat(tokens()).hasSize(1);
    }

    @Test
    @DisplayName("A creature card cast from the top of the library can pay the granted offspring")
    void grantedOffspringIsPaidWhenCastFromTheTopOfTheLibrary() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.addToBattlefield(player1, new VizierOfTheMenagerie());
        gd.playerDecks.get(player1.getId()).addFirst(new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder()
                .costChoices(CastCostChoices.paying(false, List.of("{2}"))).build());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(tokens()).singleElement()
                .satisfies(token -> assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A creature card cast from a graveyard can pay the granted offspring")
    void grantedOffspringIsPaidWhenCastFromTheGraveyard() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.addToBattlefield(player1, new LurrusOfTheDreamDen());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castFromGraveyardPaying(player1, 0, null, CastCostChoices.paying(false, List.of("{2}")));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(tokens()).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A creature card cast from exile can pay the granted offspring")
    void grantedOffspringIsPaidWhenCastFromExile() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setExile(player1, List.of(bears));
        gd.grantExilePlayPermission(bears.getId(), player1.getId(), Duration.PERMANENT);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castFromExilePaying(player1, bears.getId(), null, CastCostChoices.paying(false, List.of("{2}")));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(tokens()).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("An opponent's creature spells don't gain offspring")
    void opponentsCreatureSpellsDontGainOffspring() {
        harness.addToBattlefield(player1, new ZinniaValleysVoice());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreatureWithRepeatedCosts(player2, 0, List.of("{2}")))
                .isInstanceOf(IllegalStateException.class);
    }

    private List<Permanent> tokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
    }
}
