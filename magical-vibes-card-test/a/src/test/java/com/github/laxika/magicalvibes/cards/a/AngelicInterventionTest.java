package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BrittleEffigy;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.k.Kitesail;
import com.github.laxika.magicalvibes.cards.r.RealmbreakersGrasp;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.v.VolcanicSpite;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelicIntervention.class, RuneclawBear.class, JaceBeleren.class, BrittleEffigy.class,
        VolcanicSpite.class, RealmbreakersGrasp.class, Kitesail.class})
class AngelicInterventionTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a +1/+1 counter on a target creature and grants chosen-color protection")
    void boostsCreatureAndGrantsProtection() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        castAt(target);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();

        harness.handleListChoice(player1, "RED");

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(PermanentGrants.protectionColorsOf(gd, target)).contains(CardColor.RED);
    }

    @Test
    @DisplayName("The protection is chosen before the +1/+1 counter is put on the creature")
    void choosesProtectionBeforePuttingCounter() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        castAt(target);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.handleListChoice(player1, "RED");

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AngelicIntervention.class, RuneclawBear.class, VolcanicSpite.class})
    @DisplayName("Protection from red makes a red removal spell already on the stack do nothing")
    void protectionFromRedStopsRedSpellOnStack() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        harness.setHand(player2, List.of(new VolcanicSpite()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castInstant(player2, 0, target.getId());

        castAt(target);
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Runeclaw Bear");
        harness.assertInGraveyard(player2, "Volcanic Spite");
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({AngelicIntervention.class, RuneclawBear.class, RealmbreakersGrasp.class})
    @DisplayName("Protection from white puts a white Aura on the creature into its owner's graveyard")
    void protectionFromWhiteRemovesWhiteAura() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new RealmbreakersGrasp());
        aura.setAttachedTo(target.getId());

        castAt(target);
        harness.handleListChoice(player1, "WHITE");

        harness.assertNotOnBattlefield(player2, "Realmbreaker's Grasp");
        harness.assertInGraveyard(player2, "Realmbreaker's Grasp");
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AngelicIntervention.class, RuneclawBear.class, Kitesail.class})
    @DisplayName("Protection from colorless unattaches colorless Equipment, which stays on the battlefield")
    void protectionFromColorlessUnattachesEquipment() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new Kitesail());
        equipment.setAttachedTo(target.getId());

        castAt(target);
        harness.handleListChoice(player1, "COLORLESS");

        harness.assertOnBattlefield(player1, "Kitesail");
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can grant protection from colorless")
    void grantsProtectionFromColorless() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        castAt(target);

        harness.handleListChoice(player1, "COLORLESS");

        assertThat(PermanentGrants.hasProtectionFromColorless(gd, target)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, null)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, new Permanent(new BrittleEffigy()))).isTrue();
    }

    @Test
    @DisplayName("Grants protection to a target planeswalker without putting a +1/+1 counter on it")
    void protectsPlaneswalkerWithoutPlusOneCounter() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        target.setCounterCount(CounterType.LOYALTY, 3);
        target.setSummoningSick(false);

        castAt(target);
        harness.handleListChoice(player1, "BLUE");

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(target.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(PermanentGrants.protectionColorsOf(gd, target)).contains(CardColor.BLUE);
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetOpponentCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RuneclawBear());
        harness.setHand(player1, List.of(new AngelicIntervention()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature or planeswalker you control");
    }

    @Test
    @DisplayName("Choosing white still puts the +1/+1 counter on the creature")
    void choosingWhiteStillPutsCounterOnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        castAt(target);
        harness.handleListChoice(player1, "WHITE");

        assertThat(PermanentGrants.protectionColorsOf(gd, target)).contains(CardColor.WHITE);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a noncreature artifact you control")
    void cannotTargetOwnNoncreatureArtifact() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BrittleEffigy());
        harness.setHand(player1, List.of(new AngelicIntervention()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature or planeswalker you control");
    }

    @Test
    @DisplayName("Does nothing and asks for no choice when the target has left the battlefield")
    void removedTargetDoesNotReceiveCounterOrPromptForProtection() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        harness.setHand(player1, List.of(new AngelicIntervention()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(target);
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The protection ends at end of turn but the +1/+1 counter remains")
    void protectionExpiresButCounterRemains() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        castAt(target);
        harness.handleListChoice(player1, "COLORLESS");
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.hasProtectionFromColorless(gd, target)).isFalse();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void castAt(Permanent target) {
        harness.setHand(player1, List.of(new AngelicIntervention()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
