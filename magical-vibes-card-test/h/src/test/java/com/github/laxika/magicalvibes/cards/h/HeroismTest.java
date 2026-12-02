package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.b.BrassclawOrcs;
import com.github.laxika.magicalvibes.cards.f.FarrelitePriest;
import com.github.laxika.magicalvibes.cards.r.RiverMerfolk;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.PreventionScope;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Heroism.class, FarrelitePriest.class, BrassclawOrcs.class, RiverMerfolk.class})
class HeroismTest extends BaseCardTest {

    @Test
    @DisplayName("Declining the payment prevents the attacking red creature's combat damage")
    void decliningPreventsAttackingRedCreatureDamage() {
        addHeroismAndWhiteCreature();
        Permanent attacker = addAttacker(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.RED, 3);

        activateHeroism();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());
    }

    @Test
    @DisplayName("The prevention an unpaid attacker gets is controlled by Heroism's controller")
    void preventionIsControlledByHeroismsController() {
        addHeroismAndWhiteCreature();
        Permanent attacker = addAttacker(player2, new BrassclawOrcs());
        harness.addMana(player2, ManaColor.RED, 3);

        activateHeroism();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.preventionEffects(PreventionScope.ALL_BY_PERMANENTS))
                .filteredOn(prevention -> attacker.getId().equals(prevention.affectedPermanentId()))
                .singleElement()
                .satisfies(prevention -> assertThat(prevention.controllerId()).isEqualTo(player1.getId()));
    }

    @Test
    @DisplayName("An attacking red creature's controller may pay to deal combat damage")
    void paymentAllowsAttackingRedCreatureDamage() {
        addHeroismAndWhiteCreature();
        addAttacker(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.RED, 3);

        activateHeroism();

        harness.handleMayAbilityChosen(player2, true);
        resolveCombat(player2);

        harness.assertLife(player1, 17);
        assertThat(Prevention.preventedFromDealingCombat(gd)).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A controller who can't pay isn't asked and the attacker's combat damage is prevented")
    void controllerWhoCannotPayIsNotAsked() {
        addHeroismAndWhiteCreature();
        Permanent attacker = addAttacker(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);

        activateHeroism();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());
    }

    @Test
    @DisplayName("Heroism resolves without a payment choice when no red creature is attacking")
    void resolvesWithoutAttackingRedCreature() {
        addHeroismAndWhiteCreature();
        harness.addMana(player2, ManaColor.RED, 3);

        activateHeroism();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(Prevention.preventedFromDealingCombat(gd)).isEmpty();
    }

    @Test
    @DisplayName("Heroism cannot be activated without a white creature to sacrifice")
    void cannotActivateWithoutWhiteCreature() {
        harness.addToBattlefield(player1, new Heroism());
        harness.addToBattlefield(player1, new RiverMerfolk());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Only attacking red creatures are asked about and have their damage prevented")
    void onlyAttackingRedCreaturesAreAffected() {
        addHeroismAndWhiteCreature();
        Permanent redAttacker = addAttacker(player2, new BrassclawOrcs());
        Permanent secondRedAttacker = addAttacker(player2, new BrassclawOrcs());
        Permanent blueAttacker = addAttacker(player2, new RiverMerfolk());
        Permanent redNotAttacking = harness.addToBattlefieldAndReturn(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.RED, 6);

        activateHeroism();

        harness.handleMayAbilityChosen(player2, false);
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveCombat(player2);

        harness.assertLife(player1, 18);
        assertThat(Prevention.preventedFromDealingCombat(gd))
                .contains(redAttacker.getId(), secondRedAttacker.getId())
                .doesNotContain(redNotAttacking.getId(), blueAttacker.getId());
    }

    @Test
    @DisplayName("Each red attacker requires its own payment")
    void paymentForOneAttackerDoesNotPayForAnother() {
        addHeroismAndWhiteCreature();
        Permanent firstAttacker = addAttacker(player2, new BrassclawOrcs());
        Permanent secondAttacker = addAttacker(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.RED, 3);

        activateHeroism();

        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveCombat(player2);

        harness.assertLife(player1, 17);
        assertThat(Prevention.preventedFromDealingCombat(gd))
                .filteredOn(id -> id.equals(firstAttacker.getId()) || id.equals(secondAttacker.getId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("The payment requires red mana even when three other mana are available")
    void paymentRequiresRedMana() {
        addHeroismAndWhiteCreature();
        Permanent attacker = addAttacker(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.BLUE, 3);

        activateHeroism();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());
    }

    @Test
    @DisplayName("Resolving Heroism before attackers are declared does not prevent later attackers")
    void doesNotAffectCreaturesThatAttackAfterResolution() {
        addHeroismAndWhiteCreature();
        Permanent laterAttacker = addCreatureReady(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.RED, 3);

        harness.withAutoStop(gd.currentStep, this::activateHeroism);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        laterAttacker.setAttacking(true);
        laterAttacker.setAttackTarget(player1.getId());
        resolveCombat(player2);

        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("Paying for one activation does not bypass prevention from a later activation")
    void eachActivationRequiresAnotherPayment() {
        addHeroismAndWhiteCreature();
        addAttacker(player2, new BrassclawOrcs());
        harness.setLife(player1, 20);
        harness.addMana(player2, ManaColor.RED, 6);

        harness.withAutoStop(gd.currentStep, () -> {
            activateHeroism();
            harness.handleMayAbilityChosen(player2, true);
        });

        harness.addToBattlefield(player1, new FarrelitePriest());
        activateHeroism();
        harness.handleMayAbilityChosen(player2, false);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
    }

    private void addHeroismAndWhiteCreature() {
        harness.addToBattlefield(player1, new Heroism());
        harness.addToBattlefield(player1, new FarrelitePriest());
    }

    private void activateHeroism() {
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Farrelite Priest");
    }

    private Permanent addAttacker(Player owner, Card card) {
        Permanent attacker = addCreatureReady(owner, card);
        attacker.setAttacking(true);
        attacker.setAttackTarget(player1.getId());
        return attacker;
    }
}
