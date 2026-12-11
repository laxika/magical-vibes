package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.ArchfiendOfDespair;
import com.github.laxika.magicalvibes.cards.e.Exsanguinate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RakdosCharm;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SowerOfDiscord.class, Shock.class, ArchfiendOfDespair.class, Exsanguinate.class,
        GrizzlyBears.class, RakdosCharm.class})
class SowerOfDiscordTest extends BaseCardTest {

    @Test
    @DisplayName("In a two-player game both players are chosen without asking")
    void bothPlayersAreChosenWithoutAskingInATwoPlayerGame() {
        Permanent sower = castSowerOfDiscord();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(sower.getChosenPlayerIds()).containsExactly(player1.getId(), player2.getId());
    }

    @Test
    @DisplayName("With three players the controller chooses two of them")
    void controllerChoosesTwoOfThreePlayers() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent sower = castSowerOfDiscord();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId(), player3.getId()));

        assertThat(sower.getChosenPlayerIds()).containsExactly(player2.getId(), player3.getId());
    }

    @Test
    @DisplayName("Damage to a chosen player makes the other chosen player lose that much life")
    void damageToAChosenPlayerMakesTheOtherChosenPlayerLoseThatMuchLife() {
        castSowerOfDiscord();

        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Damage to the other chosen player also makes the first lose that much life")
    void damageToTheOtherChosenPlayerAlsoTriggersLifeLoss() {
        castSowerOfDiscord();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Damage to a creature makes no player lose life")
    void damageToACreatureDoesNotTriggerLifeLoss() {
        Permanent sower = castSowerOfDiscord();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, sower.getId());
        resolveAllTriggers();

        assertThat(sower.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Life loss that is not damage makes no player lose life")
    void lifeLossWithoutDamageDoesNotTriggerLifeLoss() {
        castSowerOfDiscord();
        harness.setHand(player1, List.of(new Exsanguinate()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, 2);
        resolveAllTriggers();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Two Sowers each trigger once, and the life loss does not trigger them again")
    void multipleSowersTriggerSeparatelyWithoutRetriggeringFromLifeLoss() {
        castSowerOfDiscord();
        castSowerOfDiscord();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 16);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Combat damage to a chosen player makes the other chosen player lose that much life")
    void combatDamageToAChosenPlayerTriggersLifeLoss() {
        castSowerOfDiscord();
        Permanent attacker = addCreatureReady(player2, new ArchfiendOfDespair());
        attacker.setAttacking(true);

        resolveCombat(player2);
        resolveAllTriggers();

        harness.assertLife(player1, 14);
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Combat damage from two creatures at once triggers once for the total")
    void combatDamageFromTwoCreaturesTriggersOnceForTheTotal() {
        castSowerOfDiscord();
        Permanent firstBear = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondBear = addCreatureReady(player2, new GrizzlyBears());
        firstBear.setAttacking(true);
        secondBear.setAttacking(true);

        resolveCombat(player2);
        resolveAllTriggers();

        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().equals("Sower of Discord's ability triggers."))
                .hasSize(1);
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Noncombat damage from two sources at once triggers once for each damaged chosen player")
    void noncombatDamageFromTwoSourcesAtOnceTriggersOncePerPlayer() {
        castSowerOfDiscord();
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new RakdosCharm()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, 2, null);
        resolveAllTriggers();

        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().equals("Sower of Discord's ability triggers."))
                .hasSize(2);
        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Lethal combat damage to Sower does not stop its trigger for damage dealt at the same time")
    void lethalCombatDamageToSowerDoesNotSuppressItsSimultaneousPlayerDamageTrigger() {
        Permanent sower = castSowerOfDiscord();
        Permanent blockedAttacker = addCreatureReady(player2, new ArchfiendOfDespair());
        Permanent unblockedAttacker = addCreatureReady(player2, new ArchfiendOfDespair());
        blockedAttacker.setAttacking(true);
        unblockedAttacker.setAttacking(true);
        sower.setBlocking(true);
        sower.addBlockingTarget(0);

        resolveCombat(player2);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Sower of Discord");
        harness.assertLife(player1, 14);
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Damage to a player who was not chosen makes no player lose life")
    void damageToAPlayerWhoWasNotChosenDoesNotTriggerLifeLoss() {
        Player player3 = harness.addOpponent("Charlie");
        castSowerOfDiscord();
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId(), player2.getId()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player3.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertLife(player3, 18);
    }

    private Permanent castSowerOfDiscord() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new SowerOfDiscord(), "{4}{B}{B}");
        harness.passBothPriorities();
        return findPermanent(player1, "Sower of Discord");
    }
}
