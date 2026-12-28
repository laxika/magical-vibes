package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.d.DwarvenTrader;
import com.github.laxika.magicalvibes.cards.s.SeaTroll;
import com.github.laxika.magicalvibes.cards.t.TormodsCrypt;
import com.github.laxika.magicalvibes.cards.w.WillowFaerie;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GiantAlbatross.class, DwarvenTrader.class, SeaTroll.class, WillowFaerie.class, TormodsCrypt.class})
class GiantAlbatrossTest extends BaseCardTest {

    /**
     * Both players have a way to make mana, so every "you may pay" in this class is asked and the test answers it with
     * the mana it adds (or without it); a payer with no way at all to pay isn't asked (CR 118.3, 608.2d).
     */
    @BeforeEach
    void everyPayerHasAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    /**
     * Blocks a lethal 5/5 creature with Giant Albatross and advances to combat damage so the
     * Albatross dies to that creature's damage, then resolves the death trigger up to its may-pay
     * prompt.
     */
    private Permanent killByCreatureUntilMayPrompt(Card creature) {
        Permanent albatross = addCreatureReady(player1, new GiantAlbatross());
        albatross.setBlocking(true);

        creature.setPower(5);
        creature.setToughness(5);
        Permanent attacker = addCreatureReady(player2, creature);
        attacker.setAttacking(true);
        blockAttackerAt(albatross, 0);

        resolveCombat(player2);
        harness.passBothPriorities();

        addAlbatrossPaymentMana();
        return attacker;
    }

    private void addAlbatrossPaymentMana() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    @Test
    @DisplayName("Pay {1}{U}; the damaging creature's controller declines 2 life, so it is destroyed")
    void payThenDamagerControllerDeclines() {
        killByCreatureUntilMayPrompt(new DwarvenTrader());

        harness.assertInGraveyard(player1, "Giant Albatross");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Dwarven Trader");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Pay {1}{U}; the damaging creature's controller pays 2 life to save it")
    void payThenDamagerControllerPaysLife() {
        killByCreatureUntilMayPrompt(new DwarvenTrader());

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertOnBattlefield(player2, "Dwarven Trader");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Decline {1}{U}: nothing is destroyed")
    void declinePayingLeavesDamagerAlone() {
        killByCreatureUntilMayPrompt(new DwarvenTrader());

        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Dwarven Trader");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A controller who can't pay 2 life gets no choice — the creature is destroyed")
    void controllerWhoCannotPayLosesTheCreature() {
        killByCreatureUntilMayPrompt(new DwarvenTrader());
        harness.setLife(player2, 1);

        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Dwarven Trader");
        harness.assertLife(player2, 1);
    }

    @Test
    @DisplayName("Paying the mana offers an independent life choice for each damaging creature")
    void offersOneChoicePerDamagingCreature() {
        Permanent albatross = addCreatureReady(player1, new GiantAlbatross());
        albatross.setAttacking(true);

        Permanent firstBlocker = addCreatureReady(player2, new WillowFaerie());
        firstBlocker.setBlocking(true);
        blockAttackerAt(firstBlocker, 0);

        Permanent secondBlocker = addCreatureReady(player2, new WillowFaerie());
        secondBlocker.setBlocking(true);
        blockAttackerAt(secondBlocker, 0);

        resolveCombat(player1);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(firstBlocker.getId(), 1));
        harness.passBothPriorities();
        addAlbatrossPaymentMana();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, true);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(findPermanents(player2, "Willow Faerie")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Willow Faerie");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Unpaid creatures are destroyed together once every controller has answered (CR 101.4)")
    void unpaidCreaturesAreDestroyedTogetherAfterTheLastAnswer() {
        Permanent albatross = addCreatureReady(player1, new GiantAlbatross());
        albatross.setAttacking(true);

        Permanent firstBlocker = addCreatureReady(player2, new WillowFaerie());
        firstBlocker.setBlocking(true);
        blockAttackerAt(firstBlocker, 0);

        Permanent secondBlocker = addCreatureReady(player2, new WillowFaerie());
        secondBlocker.setBlocking(true);
        blockAttackerAt(secondBlocker, 0);

        resolveCombat(player1);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(firstBlocker.getId(), 1));
        harness.passBothPriorities();
        addAlbatrossPaymentMana();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(findPermanents(player2, "Willow Faerie")).hasSize(2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleMayAbilityChosen(player2, false);

        assertThat(findPermanents(player2, "Willow Faerie")).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Willow Faerie", "Willow Faerie");
    }

    @Test
    @DisplayName("A creature destroyed by the ability is not saved by a regeneration shield")
    void destructionIgnoresRegenerationShield() {
        Permanent troll = killByCreatureUntilMayPrompt(new SeaTroll());
        WaitingEffects.addRegenerationShields(gd, troll.getId(), 1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Sea Troll");
        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Exiling the Albatross in response does not erase its death trigger's damage history")
    void deathTriggerStillDestroysDamagerAfterAlbatrossIsExiled() {
        Permanent albatross = addCreatureReady(player1, new GiantAlbatross());
        albatross.setBlocking(true);
        Permanent attacker = addCreatureReady(player2, new WillowFaerie());
        attacker.setAttacking(true);
        blockAttackerAt(albatross, 0);
        harness.addToBattlefield(player2, new TormodsCrypt());

        resolveCombat(player2);
        harness.assertInGraveyard(player1, "Giant Albatross");
        harness.activateAbility(player2, 1, null, player1.getId());
        harness.passBothPriorities();
        harness.assertNotInGraveyard(player1, "Giant Albatross");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(albatross.getCard());

        addAlbatrossPaymentMana();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Willow Faerie");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A creature that did not damage the Albatross is unaffected")
    void leavesUnrelatedCreatureAlone() {
        killByCreatureUntilMayPrompt(new DwarvenTrader());
        addCreatureReady(player2, new SeaTroll());

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Dwarven Trader");
        harness.assertOnBattlefield(player2, "Sea Troll");
        harness.assertLife(player2, 20);
    }
}
