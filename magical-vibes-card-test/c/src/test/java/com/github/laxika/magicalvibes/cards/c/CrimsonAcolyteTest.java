package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BreathOfDarigaaz;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BreathOfDarigaaz.class, CrimsonAcolyte.class, GrizzlyBears.class, Humility.class, Island.class,
        LightningBolt.class})
class CrimsonAcolyteTest extends BaseCardTest {

    @Test
    @DisplayName("Has protection from red")
    void hasProtectionFromRed() {
        Permanent acolyte = addCreatureReady(player1, new CrimsonAcolyte());

        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, acolyte.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection from red");
    }

    @Test
    @DisplayName("{W}: target creature gains protection from red until end of turn")
    void grantsProtectionFromRedToTargetCreature() {
        Permanent acolyte = addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(acolyte.isTapped()).isFalse();
        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.RED);
    }

    @Test
    @DisplayName("The ability can target a creature an opponent controls")
    void grantsProtectionToOpponentsCreature() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.RED);
    }

    @Test
    @DisplayName("The ability cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, island.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Granted protection prevents non-targeted red damage")
    void grantedProtectionPreventsNonTargetedRedDamage() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new BreathOfDarigaaz()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Granted protection wears off at end of turn")
    void grantedProtectionWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.RED);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).doesNotContain(CardColor.RED);
    }

    @Test
    @DisplayName("Protection from red stops red removal after the ability resolves")
    void grantedProtectionStopsRedRemoval() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Protection granted in response makes a red spell's target illegal")
    void protectionInResponseStopsRedRemoval() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player2, 0, bears.getId());
        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A tapped, summoning-sick Acolyte can activate repeatedly and target itself")
    void tappedSummoningSickAcolyteCanActivateRepeatedly() {
        Permanent acolyte = harness.addToBattlefieldAndReturn(player1, new CrimsonAcolyte());
        acolyte.setSummoningSick(true);
        acolyte.tap();
        Permanent secondAcolyte = harness.addToBattlefieldAndReturn(player1, new CrimsonAcolyte());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, 0, null, acolyte.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, secondAcolyte.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.protectionColorsOf(gd, acolyte)).contains(CardColor.RED);
        assertThat(PermanentGrants.protectionColorsOf(gd, secondAcolyte)).contains(CardColor.RED);
        assertThat(acolyte.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Printed protection prevents non-targeted red damage")
    void printedProtectionPreventsNonTargetedDamage() {
        Permanent acolyte = harness.addToBattlefieldAndReturn(player1, new CrimsonAcolyte());
        harness.setHand(player1, List.of(new BreathOfDarigaaz()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertOnBattlefield(player1, "Crimson Acolyte");
        assertThat(acolyte.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A Humility that enters after the ability resolves removes the granted protection")
    void laterHumilityRemovesGrantedProtection() {
        addCreatureReady(player1, new CrimsonAcolyte());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, bears, CardColor.RED)).isTrue();

        harness.addToBattlefield(player2, new Humility());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, bears, CardColor.RED)).isFalse();
    }
}
