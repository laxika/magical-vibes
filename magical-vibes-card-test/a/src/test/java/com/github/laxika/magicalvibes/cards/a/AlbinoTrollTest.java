package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlanchwoodTreefolk;
import com.github.laxika.magicalvibes.cards.c.Confiscate;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlbinoTroll.class, BlanchwoodTreefolk.class, Confiscate.class, Humility.class})
class AlbinoTrollTest extends BaseCardTest {

    /** An echo payer is asked only while they could possibly pay (CR 118.3, 608.2d): each player gets a mana source. */
    @BeforeEach
    void giveEchoPayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Paying the activated ability grants a regeneration shield")
    void activatedAbilityGrantsRegenerationShield() {
        Permanent troll = addTrollReady();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration shield saves Albino Troll from lethal combat damage")
    void regenerationShieldSavesTroll() {
        Permanent troll = addTrollReady();
        WaitingEffects.addRegenerationShields(gd, troll.getId(), 1);
        troll.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new BlanchwoodTreefolk());
        attacker.setAttacking(true);
        blockAttackerAt(troll, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Albino Troll");
        assertThat(troll.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
    }

    @Test
    @DisplayName("Echo does not trigger during an opponent's upkeep")
    void echoDoesNotTriggerDuringOpponentsUpkeep() {
        castAndResolveTroll();

        advanceToUpkeep(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Albino Troll");
    }

    @Test
    @DisplayName("Declining echo sacrifices Albino Troll at its next upkeep")
    void decliningEchoSacrificesTroll() {
        castAndResolveTroll();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Albino Troll");
        harness.assertInGraveyard(player1, "Albino Troll");
    }

    @Test
    @DisplayName("Paying echo keeps Albino Troll and echo does not trigger again")
    void payingEchoKeepsTrollAndIsOneShot() {
        castAndResolveTroll();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Albino Troll");

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Albino Troll");
    }

    @Test
    @DisplayName("Echo does not trigger when Albino Troll has lost all abilities")
    void abilityLossSuppressesEcho() {
        castAndResolveTroll();
        harness.addToBattlefield(player1, new Humility());

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Albino Troll");
    }

    @Test
    @DisplayName("Regeneration cannot prevent sacrifice for unpaid echo")
    void regenerationCannotPreventEchoSacrifice() {
        castAndResolveTroll();
        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(findPermanent(player1, "Albino Troll").getId())).isEqualTo(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Albino Troll");
        harness.assertInGraveyard(player1, "Albino Troll");
    }

    @Test
    @DisplayName("Paying echo spends its cost, and no echo ability is put on the stack at the following upkeep")
    void payingEchoSpendsManaAndLeavesNoLaterTrigger() {
        castAndResolveTroll();
        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Albino Troll");
    }

    @Test
    @DisplayName("A player who gains control of Albino Troll owes echo even though its first controller paid it")
    void echoTriggersForNewControllerAfterItWasPaid() {
        castAndResolveTroll();
        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);
        Permanent troll = findPermanent(player1, "Albino Troll");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Confiscate()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.castEnchantment(player2, 0, troll.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Albino Troll");

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Albino Troll");
        harness.assertInGraveyard(player1, "Albino Troll");
    }

    @Test
    @DisplayName("Regeneration can be activated while Albino Troll is tapped and summoning sick")
    void regenerationNeedsNoTapping() {
        Permanent troll = addTrollReady();
        troll.setSummoningSick(true);
        troll.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
    }

    private Permanent addTrollReady() {
        return addCreatureReady(player1, new AlbinoTroll());
    }

    private void castAndResolveTroll() {
        harness.setHand(player1, List.of(new AlbinoTroll()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Albino Troll");
    }
}
