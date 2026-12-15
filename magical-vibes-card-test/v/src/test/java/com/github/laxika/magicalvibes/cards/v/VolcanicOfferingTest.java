package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.s.SnapcasterMage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.a.ArtisanOfKozilek;
import com.github.laxika.magicalvibes.cards.b.BlastedLandscape;
import com.github.laxika.magicalvibes.cards.j.JungleBasin;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VolcanicOffering.class, BlastedLandscape.class, GrizzlyBears.class, ArtisanOfKozilek.class, JungleBasin.class,
        Omniscience.class})
class VolcanicOfferingTest extends BaseCardTest {

    @Test
    void controllerAndOpponentChooseTheTargets() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new BlastedLandscape());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new VolcanicOffering()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castInstant(player1, 0, List.of(land.getId(), creature.getId()));

        PendingInteraction.PermanentChoice opponentForLand =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentForLand.playerId()).isEqualTo(player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, land.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card instanceof BlastedLandscape)
                .anyMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    void sharedCreatureTargetTakesFourteenDamage() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new JungleBasin());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArtisanOfKozilek());
        castOffering(land, creature);
        chooseOpponentTargets(land, creature);

        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Artisan of Kozilek");
        harness.assertInGraveyard(player2, "Jungle Basin");
    }

    @Test
    void distinctTargetsEachReceiveTheirOwnEffect() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player2, new JungleBasin());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player2, new JungleBasin());
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player2, new ArtisanOfKozilek());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new ArtisanOfKozilek());
        castOffering(firstLand, firstCreature);
        chooseOpponentTargets(secondLand, secondCreature);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(firstCreature, secondCreature);
        assertThat(firstCreature.getMarkedDamage()).isEqualTo(7);
        assertThat(secondCreature.getMarkedDamage()).isEqualTo(7);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .filteredOn(card -> card instanceof JungleBasin).hasSize(2);
    }

    @Test
    void missingLandTargetsDoNotPreventCreatureDamage() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new JungleBasin());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArtisanOfKozilek());
        castOffering(land, creature);
        chooseOpponentTargets(land, creature);
        gd.playerBattlefields.get(player2.getId()).remove(land);
        harness.setGraveyard(player2, List.of(land.getCard()));

        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Artisan of Kozilek");
        harness.assertInGraveyard(player1, "Volcanic Offering");
    }

    @Test
    void chosenOpponentCanChooseAnotherOpponentsPermanents() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent land = harness.addToBattlefieldAndReturn(player3, new JungleBasin());
        Permanent creature = harness.addToBattlefieldAndReturn(player3, new ArtisanOfKozilek());
        harness.addToBattlefield(player2, new JungleBasin());
        harness.addToBattlefield(player2, new ArtisanOfKozilek());
        castOffering(land, creature);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, land.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void opponentWithoutPermanentsCanStillChooseTargets() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent land = harness.addToBattlefieldAndReturn(player3, new JungleBasin());
        Permanent creature = harness.addToBattlefieldAndReturn(player3, new ArtisanOfKozilek());
        castOffering(land, creature);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(player2.getId(), player3.getId());
    }

    @Test
    @DisplayName("A cast naming its mana cost still pays it once the opponent has chosen the targets")
    void castNamingManaCostKeepsItAcrossTheOpponentsChoices() {
        harness.addToBattlefield(player1, new Omniscience());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new BlastedLandscape());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new VolcanicOffering()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        gs.castForAlternativeCost(gd, HandAlternativeCost.MANA_COST_ID,
                () -> harness.castInstant(player1, 0, List.of(land.getId(), creature.getId())));
        chooseOpponentTargets(land, creature);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private void castOffering(Permanent land, Permanent creature) {
        harness.setHand(player1, List.of(new VolcanicOffering()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castInstant(player1, 0, List.of(land.getId(), creature.getId()));
    }

    private void chooseOpponentTargets(Permanent land, Permanent creature) {
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, land.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());
    }

    @Test
    @CardUsed(FutureSight.class)
    @DisplayName("Cast from the top of the library, an opponent chooses the targets of an opponent's choice")
    void libraryTopCastLetsTheOpponentChooseTheirTargets() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new BlastedLandscape());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new VolcanicOffering()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.ensurePriority(player1);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder()
                .targetIds(List.of(land.getId(), creature.getId())).build());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, land.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cast from exile, an opponent chooses the targets of an opponent's choice")
    void exileCastLetsTheOpponentChooseTheirTargets() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new BlastedLandscape());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        VolcanicOffering offering = exileWithPlayPermission(player1, new VolcanicOffering());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.ensurePriority(player1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(offering.getId())
                .targetIds(List.of(land.getId(), creature.getId())).build());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, land.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.findExiledCard(offering.getId())).isNull();
    }

    @Test
    @CardUsed(SnapcasterMage.class)
    @DisplayName("Flashed back through Snapcaster Mage, an opponent still chooses its other targets")
    void flashbackLetsAnOpponentChooseTargets() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new BlastedLandscape());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        VolcanicOffering offering = new VolcanicOffering();
        harness.setGraveyard(player1, List.of(offering));
        grantFlashbackWithSnapcaster(offering);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castFlashback(player1, 0, List.of(land.getId(), creature.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.stack).isEmpty();
    }

    private void grantFlashbackWithSnapcaster(Card card) {
        harness.castFromHand(player1, new SnapcasterMage(), "{1}{U}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(card.getId()));
        harness.passBothPriorities();
    }
}
