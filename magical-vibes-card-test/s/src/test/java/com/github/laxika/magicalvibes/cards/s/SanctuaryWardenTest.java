package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BackupAgent;
import com.github.laxika.magicalvibes.cards.c.CitizensCrowbar;
import com.github.laxika.magicalvibes.cards.e.ElspethResplendent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SanctuaryWarden.class, BackupAgent.class, ElspethResplendent.class, CitizensCrowbar.class})
class SanctuaryWardenTest extends BaseCardTest {

    @Test
    void entersWithShieldCountersAndMayDrawAndCreateCitizen() {
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = castWarden();

        assertThat(warden.getCounterCount(CounterType.SHIELD)).isEqualTo(2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(warden.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement()
                .satisfies(token -> {
                    assertThat(token.getCard().getName()).isEqualTo("Citizen");
                    assertThat(token.getCard().getPower()).isEqualTo(1);
                    assertThat(token.getCard().getToughness()).isEqualTo(1);
                    assertThat(token.getCard().getColor()).isEqualTo(CardColor.GREEN);
                    assertThat(token.getCard().getColors())
                            .containsExactlyInAnyOrder(CardColor.GREEN, CardColor.WHITE);
                    assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.CITIZEN);
                });
    }

    @Test
    void choosingPermanentAndCounterTypeRemovesOnlyTheChosenCounter() {
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new BackupAgent());
        otherCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        otherCreature.setCounterCount(CounterType.SHIELD, 1);
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));

        Permanent warden = castWarden();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();

        harness.handlePermanentChosen(player1, otherCreature.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                .options()).containsExactlyInAnyOrder("Remove a +1/+1 counter", "Remove a shield counter");
        harness.handleListChoice(player1, "Remove a +1/+1 counter");

        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(otherCreature.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
        assertThat(warden.getCounterCount(CounterType.SHIELD)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    void decliningDoesNotRemoveCounterDrawOrCreateToken() {
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = castWarden();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(warden.getCounterCount(CounterType.SHIELD)).isEqualTo(2);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .isEmpty();
    }

    @Test
    void attackTriggerMayRemoveCounterAndCreateCitizen() {
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = addCreatureReady(player1, new SanctuaryWarden());
        warden.setCounterCount(CounterType.SHIELD, 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(warden.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("With no countered creature or planeswalker the removal isn't offered, so nothing is drawn or created")
    void withoutEligibleCountersTheRemovalIsNotOffered() {
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = addCreatureReady(player1, new SanctuaryWarden());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new BackupAgent());
        opponentCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(warden.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawn);
        assertThat(countPermanents(player1, "Citizen")).isZero();
    }

    @Test
    void canRemoveLoyaltyFromOwnPlaneswalker() {
        Permanent elspeth = harness.addToBattlefieldAndReturn(player1, new ElspethResplendent());
        elspeth.setCounterCount(CounterType.LOYALTY, 5);
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = castWarden();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, elspeth.getId());

        assertThat(elspeth.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(warden.getCounterCount(CounterType.SHIELD)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(countPermanents(player1, "Citizen")).isEqualTo(1);
    }

    @Test
    void counterChoiceIncludesOnlyOwnCreaturesAndPlaneswalkersWithCounters() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new BackupAgent());
        ownCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent uncounteredCreature = harness.addToBattlefieldAndReturn(player1, new BackupAgent());
        Permanent ownEquipment = harness.addToBattlefieldAndReturn(player1, new CitizensCrowbar());
        ownEquipment.setCounterCount(CounterType.SHIELD, 1);
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new BackupAgent());
        opponentCreature.setCounterCount(CounterType.SHIELD, 1);
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = castWarden();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds()).containsExactlyInAnyOrder(ownCreature.getId(), warden.getId())
                .doesNotContain(uncounteredCreature.getId(), opponentCreature.getId(), ownEquipment.getId());
        harness.handlePermanentChosen(player1, ownCreature.getId());

        assertThat(ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentCreature.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
        assertThat(ownEquipment.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(countPermanents(player1, "Citizen")).isEqualTo(1);
    }

    @Test
    void triggerStillRewardsRemovingCounterAfterWardenLeavesBattlefield() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new BackupAgent());
        ownCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Card drawn = new BackupAgent();
        harness.setLibrary(player1, List.of(drawn));
        Permanent warden = castWarden();
        gd.playerBattlefields.get(player1.getId()).remove(warden);
        gd.playerGraveyards.get(player1.getId()).add(warden.getCard());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(countPermanents(player1, "Citizen")).isEqualTo(1);
    }

    private Permanent castWarden() {
        harness.setHand(player1, List.of(new SanctuaryWarden()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Sanctuary Warden");
    }
}
