package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.r.ReturnTheFavor;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MoltenLavamancer.class, Shock.class,
        ReturnTheFavor.class})
class MoltenLavamancerTest extends BaseCardTest {

    @Test
    @DisplayName("Prowess gives Molten Lavamancer +1/+1 for a noncreature spell")
    void prowessPumpsForNoncreatureSpell() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        Permanent lavamancer = findPermanent(player1, "Molten Lavamancer");
        assertThat(PermanentGrants.powerBoostOf(gd, lavamancer)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, lavamancer)).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates only one Elemental token from noncombat damage each turn")
    void createsOneElementalPerTurn() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Elemental"))
                .hasSize(1);
    }

    @Test
    @DisplayName("The Elemental trigger does not fire during an opponent's turn")
    void doesNotCreateTokenDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castInstant(player2, 0, player1.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Elemental"));
    }

    @Test
    void prowessStacksOnceForEachNoncreatureSpell() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        Permanent lavamancer = findPermanent(player1, "Molten Lavamancer");
        assertThat(PermanentGrants.powerBoostOf(gd, lavamancer)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, lavamancer)).isEqualTo(2);
    }

    @Test
    void creatureSpellDoesNotTriggerProwess() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new MoltenLavamancer()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2)
                .allSatisfy(permanent -> {
                    assertThat(PermanentGrants.powerBoostOf(gd, permanent)).isZero();
                    assertThat(PermanentGrants.toughnessBoostOf(gd, permanent)).isZero();
                });
    }

    @Test
    void ownDamageDuringOpponentsTurnDoesNotCreateToken() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
    }

    @Test
    void damageToSelfDoesNotConsumeTokenTrigger() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player1.getId());
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Elemental"))
                .hasSize(1)
                .allSatisfy(token -> {
                    assertThat(token.getCard().isToken()).isTrue();
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
                });
    }

    @Test
    void eachLavamancerCreatesItsOwnToken() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Elemental"))
                .hasSize(2);
    }

    @Test
    @DisplayName("An opponent's copy of the damage trigger creates an Elemental for that opponent")
    void opponentsCopyCreatesTheirElemental() {
        harness.addToBattlefield(player1, new MoltenLavamancer());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        copyTopAbilityAndResolveCopy();

        assertThat(findPermanents(player2, "Elemental")).hasSize(1);
        assertThat(findPermanents(player1, "Elemental")).isEmpty();
        resolveAllTriggers();
        assertThat(findPermanents(player1, "Elemental")).hasSize(1);
    }

    /** The opponent copies the ability on top of the stack, and the copy resolves; the original is still on the stack. */
    private void copyTopAbilityAndResolveCopy() {
        harness.setHand(player2, List.of(new ReturnTheFavor()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castModalInstantWithModes(player2, 0, 1, 2, new int[]{0},
                List.of(gd.stack.getLast().getTargetableId()));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
    }
}
