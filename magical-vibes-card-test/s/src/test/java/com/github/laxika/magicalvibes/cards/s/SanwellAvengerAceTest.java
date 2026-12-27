package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JhoirasFamiliar;
import com.github.laxika.magicalvibes.cards.p.PeacewalkerColossus;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SanwellAvengerAce.class, PeacewalkerColossus.class, JhoirasFamiliar.class,
        GrizzlyBears.class, Shock.class})
class SanwellAvengerAceTest extends BaseCardTest {

    @Test
    @DisplayName("Offers the exiled Vehicle and artifact creature cards, of which one spell may be cast")
    void tapTriggerOffersVehiclesAndArtifactCreaturesOnly() {
        PeacewalkerColossus vehicle = new PeacewalkerColossus();
        JhoirasFamiliar artifactCreature = new JhoirasFamiliar();
        harness.setLibrary(player1, List.of(
                vehicle, artifactCreature,
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        triggerSanwell(addCreatureReady(player1, new SanwellAvengerAce()));

        assertThat(offered()).containsExactly(vehicle, artifactCreature);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(6);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The chosen spell is cast for its mana cost, and the rest goes to the bottom of the library")
    void chosenVehicleIsCastForItsManaCost() {
        PeacewalkerColossus vehicle = new PeacewalkerColossus();
        harness.setLibrary(player1, List.of(
                vehicle, new JhoirasFamiliar(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        triggerSanwell(addCreatureReady(player1, new SanwellAvengerAce()));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(5);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(vehicle.getId()));
    }

    @Test
    @DisplayName("A spell whose costs can't be paid isn't cast, as its mana cost isn't waived")
    void spellThatCannotBePaidForIsNotCast() {
        PeacewalkerColossus vehicle = new PeacewalkerColossus();
        harness.setLibrary(player1, List.of(vehicle));

        triggerSanwell(addCreatureReady(player1, new SanwellAvengerAce()));
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(vehicle);
    }

    private List<Card> offered() {
        return gd.pendingMayAbilities.stream().map(PendingMayAbility::sourceCard).toList();
    }

    @Test
    @DisplayName("While an artifact creature you control attacks, damage to Sanwell is prevented")
    void preventsDamageWhileAnArtifactCreatureAttacks() {
        Permanent sanwell = addCreatureReady(player1, new SanwellAvengerAce());
        Permanent artifactCreature = addCreatureReady(player1, new JhoirasFamiliar());
        artifactCreature.setAttacking(true);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, sanwell.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(sanwell.getId()));
    }

    private void triggerSanwell(Permanent sanwell) {
        sanwell.tap();
        harness.inMutationScope(() -> gd.rulesEvents.occur(new TapEvent.BecameTapped(sanwell, null, true)));
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
    }
}
