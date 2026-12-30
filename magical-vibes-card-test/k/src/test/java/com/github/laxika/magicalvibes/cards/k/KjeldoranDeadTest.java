package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KjeldoranDead.class, GrizzlyBears.class, Swamp.class})
class KjeldoranDeadTest extends BaseCardTest {

    // ===== ETB: sacrifice a creature =====

    @Test
    @DisplayName("ETB sacrifices Kjeldoran Dead itself when it is the only creature")
    void etbSacrificesItselfWhenOnlyCreature() {
        harness.castFromHand(player1, new KjeldoranDead(), "{B}");
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Kjeldoran Dead");
        harness.assertInGraveyard(player1, "Kjeldoran Dead");
    }

    @Test
    @DisplayName("ETB sacrifices a creature rather than a noncreature permanent")
    void etbOnlyConsidersCreaturesForSacrifice() {
        harness.addToBattlefield(player1, new Swamp());

        harness.castFromHand(player1, new KjeldoranDead(), "{B}");
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Kjeldoran Dead");
        harness.assertInGraveyard(player1, "Kjeldoran Dead");
        harness.assertOnBattlefield(player1, "Swamp");
    }

    @Test
    @DisplayName("ETB lets controller choose which creature to sacrifice; Kjeldoran Dead can be spared")
    void etbControllerChoosesToSacrificeOtherCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        harness.castFromHand(player1, new KjeldoranDead(), "{B}");
        resolveAllTriggers();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.RecordChosenPermanents.class);

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.handlePermanentChosen(player1, bears.getId());

        harness.assertOnBattlefield(player1, "Kjeldoran Dead");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("ETB cannot sacrifice an opponent's creature")
    void etbCannotSacrificeOpponentsCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castFromHand(player1, new KjeldoranDead(), "{B}");
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Kjeldoran Dead");
        harness.assertNotOnBattlefield(player1, "Kjeldoran Dead");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Regeneration cannot prevent the ETB sacrifice")
    void regenerationCannotPreventSacrifice() {
        harness.castFromHand(player1, new KjeldoranDead(), "{B}");
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.regenerationShieldCount(findPermanent(player1, "Kjeldoran Dead").getId())).isEqualTo(1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Kjeldoran Dead");
        harness.assertInGraveyard(player1, "Kjeldoran Dead");
    }

    @Test
    @DisplayName("Regeneration can be activated while tapped and summoning sick")
    void regenerationCanBeActivatedWhileTappedAndSummoningSick() {
        Permanent perm = harness.addToBattlefieldAndReturn(player1, new KjeldoranDead());
        perm.setSummoningSick(true);
        perm.tap();
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(perm.getId())).isEqualTo(1);
        assertThat(perm.isTapped()).isTrue();
    }

    // ===== {B}: Regenerate =====

    @Test
    @DisplayName("Activating {B} grants a regeneration shield")
    void regenerationAbilityGrantsShield() {
        Permanent perm = addCreatureReady(player1, new KjeldoranDead());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(perm.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration ability requires black mana")
    void regenerationAbilityRequiresBlackMana() {
        addCreatureReady(player1, new KjeldoranDead());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Activating regeneration ability spends one black mana")
    void regenerationAbilitySpendsBlackMana() {
        addCreatureReady(player1, new KjeldoranDead());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Activating regeneration ability does not tap Kjeldoran Dead")
    void regenerationAbilityDoesNotTapCreature() {
        Permanent perm = addCreatureReady(player1, new KjeldoranDead());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(perm.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Regeneration shield saves Kjeldoran Dead from lethal combat damage")
    void regenerationSavesFromLethalCombat() {
        Permanent perm = addCreatureReady(player1, new KjeldoranDead());
        WaitingEffects.addRegenerationShields(gd, perm.getId(), 1);
        perm.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        blockAttackerAt(perm, 0);

        resolveCombat(player2);

        Permanent survivor = findPermanent(player1, "Kjeldoran Dead");
        assertThat(survivor.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(survivor.getId())).isEqualTo(0);
    }

}
