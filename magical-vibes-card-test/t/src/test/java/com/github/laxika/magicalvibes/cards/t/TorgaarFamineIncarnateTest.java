package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AlexiosDeimosOfKosmos;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.m.MuldrothaTheGravetide;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TorgaarFamineIncarnate.class, TolarianScholar.class, Forest.class, MuldrothaTheGravetide.class, AlexiosDeimosOfKosmos.class})
class TorgaarFamineIncarnateTest extends BaseCardTest {

    @Test
    @DisplayName("Cast with full mana cost (no sacrifices), ETB sets opponent life to 10")
    void castWithFullManaCostSetsOpponentLifeTo10() {
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB trigger

        assertThat(gd.getLife(player2.getId())).isEqualTo(10);
        harness.assertOnBattlefield(player1, "Torgaar, Famine Incarnate");
    }

    @Test
    @DisplayName("Cast with sacrifice reduces mana cost by 2 per creature")
    void castWithSacrificeReducesCost() {
        // Add a creature to battlefield to sacrifice
        Permanent creature1 = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());

        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        // {6}{B}{B} minus 2 for sacrificing 1 creature = {4}{B}{B}
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(), List.of(creature1.getId()));
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB trigger

        assertThat(gd.getLife(player2.getId())).isEqualTo(10);
        // Sacrificed creature should be gone
        harness.assertNotOnBattlefield(player1, "Tolarian Scholar");
    }

    @Test
    @DisplayName("Cast with multiple sacrifices reduces cost further")
    void castWithMultipleSacrificesReducesCostFurther() {
        Permanent creature1 = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Permanent creature2 = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Permanent creature3 = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());

        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        // {6}{B}{B} minus 6 for sacrificing 3 creatures = {B}{B}
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(),
                List.of(creature1.getId(), creature2.getId(), creature3.getId()));
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB trigger

        assertThat(gd.getLife(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("ETB can target self (controller)")
    void etbCanTargetSelf() {
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        // Set player1 life to something other than 10
        harness.setLife(player1, 25);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player1.getId(), List.of());
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB trigger

        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("ETB sets life to 10 even if target has less than 10 life")
    void etbSetsLifeTo10EvenIfBelow() {
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        // Set opponent life to below 10
        harness.setLife(player2, 5);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB trigger

        // Life becomes 10 (which is a gain from 5)
        assertThat(gd.getLife(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("ETB with no target chosen does not change any life total")
    void etbWithNoTargetDoesNothing() {
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        int p1Life = gd.getLife(player1.getId());
        int p2Life = gd.getLife(player2.getId());

        // Cast with null target (up to one — choose zero)
        harness.castCreatureWithSacrificeForReduction(player1, 0, null, List.of());
        harness.passBothPriorities(); // resolve creature spell

        assertThat(gd.getLife(player1.getId())).isEqualTo(p1Life);
        assertThat(gd.getLife(player2.getId())).isEqualTo(p2Life);
    }

    @Test
    @DisplayName("Cannot sacrifice non-creatures for cost reduction")
    void cannotSacrificeNonCreatures() {
        // Add a non-creature permanent (land)
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.castCreatureWithSacrificeForReduction(
                player1, 0, player2.getId(), List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not eligible to reduce this spell's cost");
    }

    @Test
    @DisplayName("Sacrificed creatures go to graveyard")
    void sacrificedCreaturesGoToGraveyard() {
        Permanent creature1 = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());

        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(), List.of(creature1.getId()));
        harness.passBothPriorities(); // resolve creature spell

        harness.assertInGraveyard(player1, "Tolarian Scholar");
    }

    @Test
    @DisplayName("ETB sets Commander life to half the starting total, rather than 10")
    void etbUsesCommanderStartingLifeTotal() {
        gd.format = DeckFormat.COMMANDER;
        harness.setLife(player1, 40);
        harness.setLife(player2, 35);
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        assertThat(gd.getLife(player1.getId())).isEqualTo(40);
    }

    @Test
    @DisplayName("More creatures can be sacrificed than needed to remove the generic cost")
    void canSacrificeMoreThanThreeCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Permanent fourth = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(),
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId()));

        harness.assertNotOnBattlefield(player1, "Tolarian Scholar");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Torgaar, Famine Incarnate");
        assertThat(gd.getLife(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Cannot sacrifice an opponent's creature for cost reduction")
    void cannotSacrificeOpponentsCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new TolarianScholar());
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.castCreatureWithSacrificeForReduction(
                player1, 0, player2.getId(), List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Tolarian Scholar");
    }

    @Test
    @DisplayName("Sacrifice discount also applies when casting from the graveyard with Muldrotha")
    void sacrificeDiscountAppliesToGraveyardCast() {
        harness.addToBattlefield(player1, new MuldrothaTheGravetide());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        harness.setGraveyard(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castFromGraveyardWithSacrifices(player1, 0, player2.getId(), List.of(creature.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Torgaar, Famine Incarnate");
        harness.assertNotOnBattlefield(player1, "Tolarian Scholar");
        harness.assertInGraveyard(player1, "Tolarian Scholar");
        assertThat(gd.getLife(player2.getId())).isEqualTo(10);
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class})
    @DisplayName("Sacrificing Gravebane Zombie under an opponent's Kalitas asks library-or-Kalitas before anything is paid, and both sacrifices still reduce the cost")
    void costReductionSacrificeAsksTheDeathReplacementBeforePayment() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Permanent scholar = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Card torgaar = new TorgaarFamineIncarnate();
        harness.setHand(player1, List.of(torgaar));
        // {6}{B}{B} minus 2 for each of the two sacrificed creatures = {2}{B}{B}
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(),
                List.of(zombie.getId(), scholar.getId()));

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player1, "Gravebane Zombie");
        harness.assertOnBattlefield(player1, "Tolarian Scholar");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(torgaar);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);

        harness.handleListChoice(player1, "Put it into its owner's library");

        harness.assertNotOnBattlefield(player1, "Gravebane Zombie");
        harness.assertNotOnBattlefield(player1, "Tolarian Scholar");
        assertThat(gd.findExiledCard(scholar.getCard().getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(torgaar.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class})
    @DisplayName("Cast from the graveyard with Muldrotha, the cost-reduction sacrifices ask Gravebane Zombie's question before anything is paid")
    void graveyardCastCostReductionSacrificeAsksTheDeathReplacementBeforePayment() {
        harness.addToBattlefield(player1, new MuldrothaTheGravetide());
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Permanent scholar = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Card torgaar = new TorgaarFamineIncarnate();
        harness.setGraveyard(player1, List.of(torgaar));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFromGraveyardWithSacrifices(player1, 0, player2.getId(),
                List.of(zombie.getId(), scholar.getId()));

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player1, "Gravebane Zombie");
        harness.assertOnBattlefield(player1, "Tolarian Scholar");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(torgaar);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);

        harness.handleListChoice(player1, "Put it into its owner's library");

        harness.assertNotOnBattlefield(player1, "Gravebane Zombie");
        harness.assertNotOnBattlefield(player1, "Tolarian Scholar");
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(torgaar.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class})
    @DisplayName("Cast as a commander, the cost-reduction sacrifices ask Gravebane Zombie's question before anything is paid")
    void commanderCastCostReductionSacrificeAsksTheDeathReplacementBeforePayment() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Permanent scholar = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        Card torgaar = new TorgaarFamineIncarnate();
        torgaar.setOwnerId(player1.getId());
        torgaar.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), torgaar);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(torgaar)));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        gs.castCommander(gd, player1, torgaar.getId(), () -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanents(CostKey.additional(0),
                        List.of(zombie.getId(), scholar.getId()))).build()));

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player1, "Gravebane Zombie");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(torgaar);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);

        harness.handleListChoice(player1, "Put it into its owner's library");

        harness.assertNotOnBattlefield(player1, "Gravebane Zombie");
        harness.assertNotOnBattlefield(player1, "Tolarian Scholar");
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(torgaar.getId());
            assertThat(entry.getSourceZone()).isEqualTo(Zone.COMMAND);
        });
        assertThat(gd.commanderTaxByCardId.get(torgaar.getId())).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A creature that can't be sacrificed can't be chosen to reduce the cost")
    void creatureThatCantBeSacrificedDoesNotReduceCost() {
        Permanent alexios = harness.addToBattlefieldAndReturn(player1, new AlexiosDeimosOfKosmos());
        Permanent scholar = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        harness.setHand(player1, List.of(new TorgaarFamineIncarnate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castCreatureWithSacrificeForReduction(player1, 0, player2.getId(),
                List.of(alexios.getId(), scholar.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be sacrificed");

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(alexios, scholar);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(2);
        harness.assertInHand(player1, "Torgaar, Famine Incarnate");
    }
}
