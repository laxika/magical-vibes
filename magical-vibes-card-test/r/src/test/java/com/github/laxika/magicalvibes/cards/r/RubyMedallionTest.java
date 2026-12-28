package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.c.CommuneWithLava;
import com.github.laxika.magicalvibes.cards.f.FightingDrake;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.cards.l.LowlandGiant;
import com.github.laxika.magicalvibes.cards.s.SearingTouch;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RubyMedallion.class, LowlandGiant.class, FightingDrake.class, SearingTouch.class})
class RubyMedallionTest extends BaseCardTest {

    @Test
    @DisplayName("Red spells you cast cost {1} less")
    void redSpellsCostOneLess() {
        harness.addToBattlefield(player1, new RubyMedallion());
        // Lowland Giant costs {2}{R}{R} — with the {1} reduction three mana is enough
        harness.setHand(player1, List.of(new LowlandGiant()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Lowland Giant"));
    }

    @Test
    @DisplayName("Non-red spells are not reduced")
    void nonRedSpellsNotReduced() {
        harness.addToBattlefield(player1, new RubyMedallion());
        // Fighting Drake costs {2}{U}{U} — not red, so three mana is not enough
        harness.setHand(player1, List.of(new FightingDrake()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The reduction only applies to the controller's spells")
    void opponentSpellsNotReduced() {
        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.setHand(player2, List.of(new LowlandGiant()));
        harness.addMana(player2, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The reduction does not remove colored mana requirements")
    void reductionOnlyRemovesGenericMana() {
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.setHand(player1, List.of(new LowlandGiant()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Multiple Ruby Medallions stack without reducing colored mana")
    void multipleMedallionsStack() {
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.setHand(player1, List.of(new LowlandGiant()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Lowland Giant");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("The reduction cannot replace the red mana of a spell with no generic cost")
    void spellWithOnlyColoredCostStillRequiresRedMana() {
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.setHand(player1, List.of(new SearingTouch()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    @DisplayName("The reduction applies to the total spell cost including buyback")
    void reductionAppliesToBuybackAdditionalCost() {
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.setHand(player1, List.of(new SearingTouch()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castInstantWithBuyback(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertInHand(player1, "Searing Touch");
        harness.assertNotInGraveyard(player1, "Searing Touch");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({FireIce.class, GrizzlyBears.class})
    @DisplayName("Doesn't reduce the blue half of a red and blue split card cast from the hand")
    void doesNotReduceBlueSplitHalfFromHand() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareMainPhase();
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.setHand(player1, List.of(new FireIce()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, 1, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({FireIce.class, FutureSight.class, GrizzlyBears.class})
    @DisplayName("Doesn't reduce the blue half of a red and blue split card cast from the library top")
    void doesNotReduceBlueSplitHalfFromLibraryTop() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareMainPhase();
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new FireIce()));
        // Only Ice, a blue spell, is evaluated as it is cast (CR 709.3a), so its {1}{U} isn't reduced.
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().xValue(1).targetId(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @CardUsed({FireIce.class, CommuneWithLava.class, GrizzlyBears.class})
    @DisplayName("Doesn't reduce the blue half of a red and blue split card cast from exile")
    void doesNotReduceBlueSplitHalfFromExile() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card fireIce = new FireIce();
        prepareMainPhase();
        harness.setLibrary(player1, List.of(fireIce));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(fireIce.getId()).xValue(1).targetId(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @CardUsed({FireIce.class, YawgmothsWill.class, GrizzlyBears.class})
    @DisplayName("Doesn't reduce the blue half of a red and blue split card cast from the graveyard")
    void doesNotReduceBlueSplitHalfFromGraveyard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareMainPhase();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(new FireIce()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.addToBattlefield(player1, new RubyMedallion());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).xValue(1).targetId(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isFalse();
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
