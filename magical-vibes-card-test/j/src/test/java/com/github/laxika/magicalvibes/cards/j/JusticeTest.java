package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.a.ActOfAggression;
import com.github.laxika.magicalvibes.cards.b.BalduvianBarbarians;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.f.FolkOfThePines;
import com.github.laxika.magicalvibes.cards.f.FreneticRaptor;
import com.github.laxika.magicalvibes.cards.g.GempalmIncinerator;
import com.github.laxika.magicalvibes.cards.g.GhostlyFlame;
import com.github.laxika.magicalvibes.cards.g.GoblinTurncoat;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.m.Manabarbs;
import com.github.laxika.magicalvibes.cards.m.MoorFiend;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Justice.class, ActOfAggression.class, BalduvianBarbarians.class, BalduvianBears.class, Incinerate.class,
        FolkOfThePines.class, Pyroclasm.class, MoorFiend.class, Manabarbs.class, Mountain.class})
class JusticeTest extends BaseCardTest {

    @Test
    @DisplayName("The red creature's controller as the ability resolves is dealt the damage")
    void sourcesControllerAsTheAbilityResolvesIsDealtTheDamage() {
        Permanent attacker = addCreatureReady(player1, new BalduvianBarbarians());
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        attacker.setAttacking(true);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, this::resolveCombat);

        assertThat(gd.stack).hasSize(1);
        harness.setHand(player2, List.of(new ActOfAggression()));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castAndResolveInstant(player2, 0, attacker.getId());
        harness.assertOnBattlefield(player2, "Balduvian Barbarians");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 14);
    }

    @Test
    @CardUsed({Justice.class, GhostlyFlame.class, Incinerate.class})
    @DisplayName("A red spell still triggers Justice while Ghostly Flame makes it a colorless source of damage")
    void redSpellTriggersJusticeUnderGhostlyFlame() {
        harness.addToBattlefield(player2, new Justice());
        harness.addToBattlefield(player2, new GhostlyFlame());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Incinerate()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities(); // Justice resolves: 3 to Incinerate's controller (player1)

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("A red spell dealing damage reflects that much to the spell's controller")
    void redSpellDamageReflectedToController() {
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Incinerate()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities(); // Justice resolves: 3 to Incinerate's controller (player1)

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @CardUsed({Justice.class, GempalmIncinerator.class, GoblinTurncoat.class, FreneticRaptor.class})
    @DisplayName("Damage a cycled red card's trigger deals from the graveyard does not trigger Justice")
    void redCardsTriggerFromGraveyardDoesNotTrigger() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FreneticRaptor());
        harness.addToBattlefield(player1, new GoblinTurncoat());
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new GempalmIncinerator()));
        harness.setLibrary(player1, List.of(new GoblinTurncoat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A red creature's combat damage reflects that much to its controller")
    void redCreatureCombatDamageReflectedToController() {
        Permanent attacker = addCreatureReady(player1, new BalduvianBarbarians());
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        attacker.setAttacking(true);

        resolveCombat();
        harness.passBothPriorities(); // combat damage: player2 takes 3, Justice trigger queued
        harness.passBothPriorities(); // Justice resolves: 3 to attacker's controller (player1)

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("A red creature dealing damage to a blocker reflects that much to its controller")
    void redCreatureDamageToBlockerReflectedToController() {
        Permanent attacker = addCreatureReady(player1, new BalduvianBarbarians());
        Permanent blocker = addCreatureReady(player2, new BalduvianBears());
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        attacker.setAttacking(true);

        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();
        harness.passBothPriorities(); // Justice resolves: 3 to the attacker's controller

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("A non-red source dealing damage does not trigger Justice")
    void nonRedSourceDoesNotTrigger() {
        Permanent attacker = addCreatureReady(player1, new BalduvianBears());
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        attacker.setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A red spell damaging several creatures reflects the summed total once")
    void massDamageReflectsSummedTotal() {
        harness.addToBattlefield(player1, new FolkOfThePines()); // 2/5
        harness.addToBattlefield(player1, new FolkOfThePines()); // 2/5
        harness.addToBattlefield(player2, new FolkOfThePines()); // 2/5
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new Pyroclasm()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.passBothPriorities(); // Justice resolves: 6 to Pyroclasm's controller (player1)

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(14);
    }

    @Test
    void deadRedCreatureStillTriggersJustice() {
        Permanent attacker = addCreatureReady(player1, new BalduvianBarbarians());
        Permanent blocker = addCreatureReady(player2, new MoorFiend());
        harness.addToBattlefield(player2, new Justice());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Paying {W}{W} at upkeep keeps Justice on the battlefield")
    void payAtUpkeepKeepsIt() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player1, new Justice());

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve trigger → may-pay prompt
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Justice");
    }

    @Test
    @DisplayName("Declining to pay at upkeep sacrifices Justice")
    void declineAtUpkeepSacrificesIt() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player1, new Justice());

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve trigger → may-pay prompt

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Justice");
    }

    @Test
    void redNoncreaturePermanentDamageDoesNotTriggerJustice() {
        harness.addToBattlefield(player1, new Manabarbs());
        harness.addToBattlefield(player2, new Justice());
        harness.addToBattlefield(player2, new Mountain());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.tapPermanent(player2, 1);
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }

    @Test
    void controllersOwnRedSpellAlsoTriggersJustice() {
        harness.addToBattlefield(player1, new Justice());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new Incinerate()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, player1.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 14);
    }

    @Test
    void opponentsUpkeepDoesNotRequirePayment() {
        harness.addToBattlefield(player1, new Justice());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertOnBattlefield(player1, "Justice");
    }

    @Test
    @DisplayName("Insufficient white mana cannot pay upkeep")
    void insufficientWhiteManaCannotPayUpkeep() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player1, new Justice());
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Justice");
        harness.assertInGraveyard(player1, "Justice");
    }
}
