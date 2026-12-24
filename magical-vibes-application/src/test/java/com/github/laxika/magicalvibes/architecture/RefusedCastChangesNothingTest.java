package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.d.DreamHalls;
import com.github.laxika.magicalvibes.cards.f.Fireball;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NahirisSacrifice;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.p.Pyrotechnics;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SnuffOut;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TerrorOfThePeaks;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A cast whose costs can't all be paid is an illegal action that is reversed as a whole (CR 601.2h, 734.1): no part of
 * its costs was paid. Compares the game by its values with a copy made before the cast.
 */
@CardUsed({Capsize.class, DarksteelIngot.class, DreamHalls.class, Fireball.class, GrizzlyBears.class,
        NahirisSacrifice.class, Opt.class, Pyrotechnics.class, Shock.class,
        SnuffOut.class, Swamp.class, TerrorOfThePeaks.class})
@DisplayName("A refused cast changes nothing")
class RefusedCastChangesNothingTest extends BaseCardTest {

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new DreamHalls());
    }

    private void assertRefused(String message, Runnable cast) {
        harness.ensurePriority(player1);
        GameData before = gd.simulationCopy();

        assertThatThrownBy(cast::run).isInstanceOf(IllegalStateException.class).hasMessageContaining(message);

        assertThat(SimulationCopyProbe.difference(gd, before, SimulationCopyCompletenessTest.EXCEPTIONS)).isNull();
    }

    private void castDiscarding(CastRequest.Builder cast) {
        harness.castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(), () -> gs.playCard(gd, player1,
                cast.pay(CostPayment.handCard(CostKey.alternativeCost(0), 1)).build()));
    }

    @Test
    @DisplayName("No card is discarded for an alternative cost when the buyback cost's mana is missing")
    void buybackManaMissing() {
        UUID target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new Capsize(), new Opt()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertRefused("Not enough mana",
                () -> castDiscarding(CastRequest.forCard(0).targetId(target).buyback(true)));

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castDiscarding(CastRequest.forCard(0).targetId(target).buyback(true));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Opt");
    }

    @Test
    @DisplayName("No card is discarded for an alternative cost when a second target's mana is missing")
    void perTargetManaMissing() {
        UUID target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new Fireball(), new Shock()));
        CastRequest cast = CastRequest.forCard(0).targetIds(List.of(target, player2.getId())).build();

        assertRefused("Not enough mana", () -> castDiscarding(cast.toBuilder()));

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castDiscarding(cast.toBuilder());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    @DisplayName("No life is paid for an alternative cost when all the cast's life payments together exceed the life total")
    void lifePaymentsTogetherExceedLifeTotal() {
        harness.addToBattlefield(player1, new Swamp());
        UUID terror = harness.addToBattlefieldAndReturn(player2, new TerrorOfThePeaks()).getId();
        harness.setHand(player1, List.of(new SnuffOut()));
        harness.setLife(player1, 6);

        Runnable cast = () -> harness.castNaming(HandAlternativeCost.Source.PRINTED.id(),
                () -> harness.castInstantWithAlternateCost(player1, 0, terror, List.of()));

        assertRefused("life", cast);

        harness.setLife(player1, 8);
        cast.run();
        harness.assertLife(player1, 1);
    }

    @Test
    @DisplayName("No mana is paid for a spell whose damage isn't divided completely")
    void damageNotDividedCompletely() {
        UUID target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new Pyrotechnics()));
        harness.addMana(player1, ManaColor.RED, 5);

        assertRefused("Damage assignments must sum to 4",
                () -> harness.castSorcery(player1, 0, Map.of(target, 3)));

        harness.castSorcery(player1, 0, Map.of(target, 4));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Nothing is sacrificed for a spell that divides another amount than the sacrifice sets")
    void damageNotTheSacrificedManaValue() {
        UUID sacrifice = harness.addToBattlefieldAndReturn(player1, new DarksteelIngot()).getId();
        UUID target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new NahirisSacrifice()));
        harness.addMana(player1, ManaColor.RED, 2);
        CastRequest cast = CastRequest.forCard(0).damageAssignments(Map.of(target, 2))
                .pay(CostPayment.permanent(CostKey.additional(0), sacrifice)).build();

        assertRefused("Damage assignments must sum to 3", () -> gs.playCard(gd, player1, cast));

        gs.playCard(gd, player1, cast.toBuilder().damageAssignments(Map.of(target, 3)).build());
        harness.assertInGraveyard(player1, "Darksteel Ingot");
    }
}
