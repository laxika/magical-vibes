package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SageOfTheBeyond.class, GrizzlyBears.class, SenTriplets.class,
        FireIce.class, FutureSight.class})
class SageOfTheBeyondTest extends BaseCardTest {

    @Test
    void reducesTheCostOfSpellsCastFromOutsideTheHand() {
        harness.addToBattlefield(player1, new SageOfTheBeyond());

        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));
        harness.addMana(player1, ManaColor.GREEN, 1);
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        GrizzlyBears graveyardCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCreature));
        grantGraveyardPlay(graveyardCreature.getId(), player1.getId());
        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void canBeForetoldAndCastOnALaterTurn() {
        SageOfTheBeyond sage = new SageOfTheBeyond();
        harness.setHand(player1, List.of(sage));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.foretell(player1, 0);

        ExiledCardEntry entry = gd.findExiledCard(sage.getId());
        assertThat(entry).isNotNull();
        assertThat(entry.faceDown()).isTrue();
        assertThat(gd.foretoldCards).containsKey(sage.getId());

        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, sage.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sage of the Beyond");
    }

    @Test
    void reducesAnotherSagesForetellCost() {
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        SageOfTheBeyond sage = new SageOfTheBeyond();
        harness.setHand(player1, List.of(sage));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, sage.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    void multipleSagesStackTheirReductionsButDoNotReduceColoredMana() {
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        SageOfTheBeyond sage = new SageOfTheBeyond();
        harness.setHand(player1, List.of(sage));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, sage.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, sage.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    void doesNotReduceAnOpponentsForetoldSpell() {
        harness.addToBattlefield(player2, new SageOfTheBeyond());
        SageOfTheBeyond sage = new SageOfTheBeyond();
        harness.setHand(player1, List.of(sage));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, sage.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, sage.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sage of the Beyond");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    void cannotCastOnTheTurnItWasForetold() {
        SageOfTheBeyond sage = new SageOfTheBeyond();
        harness.setHand(player1, List.of(sage));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.foretell(player1, 0);

        assertThatThrownBy(() -> harness.castFromExile(player1, sage.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(sage.getId())).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void spellCostReductionDoesNotReduceTheForetellSpecialAction() {
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        SageOfTheBeyond sage = new SageOfTheBeyond();
        harness.setHand(player1, List.of(sage));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.foretell(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Sage of the Beyond");
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.foretell(player1, 0);

        assertThat(gd.findExiledCard(sage.getId())).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A spell cast from an opponent's hand costs {2} less, as it isn't cast from your hand")
    void reducesSpellsCastFromAnOpponentsHand() {
        harness.addToBattlefield(player1, new SenTriplets());
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castCreature(player1, 0));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("An opponent's hand offers a spell the reduction makes affordable")
    void offersTheReducedSpellInAnOpponentsHand() {
        harness.addToBattlefield(player1, new SenTriplets());
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player2, List.of(bears));
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThat(GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                .legalHandCasts(gd, player1.getId(), player2.getId(), gd.playerManaPools.get(player1.getId())))
                .anyMatch(option -> bears.getId().equals(option.cardId()));
    }

    @Test
    @DisplayName("Half of a split card on top of the library costs {2} less, as it isn't cast from your hand")
    void reducesHalfOfASplitCardOnTopOfTheLibrary() {
        harness.addToBattlefield(player1, new SageOfTheBeyond());
        harness.addToBattlefield(player1, new FutureSight());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new FireIce(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        gs.playCardFromLibraryTop(gd, player1,
                CastRequest.builder().xValue(1).targetId(bears.getId()).build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }
}
