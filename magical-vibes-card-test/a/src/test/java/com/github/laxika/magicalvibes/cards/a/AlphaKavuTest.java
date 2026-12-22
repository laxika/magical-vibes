package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlphaKavu.class, AmphibiousKavu.class, AuroraGriffin.class, AmoeboidChangeling.class, Terminate.class})
class AlphaKavuTest extends BaseCardTest {

    private void addReadyAlphaKavu() {
        addCreatureReady(player1, new AlphaKavu());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }

    @Test
    @DisplayName("Ability gives target Kavu -1/+1 until end of turn")
    void weakensAndToughensTargetKavu() {
        addReadyAlphaKavu();
        harness.addToBattlefield(player1, new AmphibiousKavu());

        UUID targetId = harness.getPermanentId(player1, "Amphibious Kavu");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        Permanent kavu = findPermanent(player1, "Amphibious Kavu");
        assertThat(gqs.getEffectivePower(gd, kavu)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boost wears off at end of turn")
    void boostWearsOff() {
        addReadyAlphaKavu();
        harness.addToBattlefield(player1, new AmphibiousKavu());

        UUID targetId = harness.getPermanentId(player1, "Amphibious Kavu");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        Permanent kavu = findPermanent(player1, "Amphibious Kavu");
        assertThat(gqs.getEffectivePower(gd, kavu)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kavu)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ability cannot target a non-Kavu creature")
    void rejectsNonKavuTarget() {
        addReadyAlphaKavu();
        harness.addToBattlefield(player1, new AuroraGriffin());

        UUID targetId = harness.getPermanentId(player1, "Aurora Griffin");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Ability can target an opponent's Kavu")
    void targetsOpponentControlledKavu() {
        addReadyAlphaKavu();
        harness.addToBattlefield(player2, new AmphibiousKavu());

        UUID targetId = harness.getPermanentId(player2, "Amphibious Kavu");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        Permanent kavu = findPermanent(player2, "Amphibious Kavu");
        assertThat(gqs.getEffectivePower(gd, kavu)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Ability does not tap Alpha Kavu")
    void abilityDoesNotTapSource() {
        addReadyAlphaKavu();
        UUID targetId = harness.getPermanentId(player1, "Alpha Kavu");

        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Alpha Kavu").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Ability can be activated while tapped and summoning sick")
    void activatesWhileTappedAndSummoningSick() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AlphaKavu());
        source.setSummoningSick(true);
        source.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, source.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, source)).isEqualTo(3);
        assertThat(source.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Repeated activations stack and can reduce power below zero")
    void repeatedActivationsStack() {
        addReadyAlphaKavu();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        Permanent source = findPermanent(player1, "Alpha Kavu");

        for (int i = 0; i < 3; i++) {
            harness.activateAbility(player1, 0, null, source.getId());
            harness.passBothPriorities();
        }

        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(-1);
        assertThat(gqs.getEffectiveToughness(gd, source)).isEqualTo(5);
        assertThat(source.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Ability requires both the generic and green mana")
    void rejectsActivationWithoutGenericMana() {
        addCreatureReady(player1, new AlphaKavu());
        harness.addMana(player1, ManaColor.GREEN, 1);
        UUID targetId = harness.getPermanentId(player1, "Alpha Kavu");

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ability can target a changeling because it is a Kavu")
    void targetsChangeling() {
        addReadyAlphaKavu();
        Permanent changeling = harness.addToBattlefieldAndReturn(player2, new AmoeboidChangeling());

        harness.activateAbility(player1, 0, null, changeling.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, changeling)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, changeling)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ability does nothing if its target stops being a Kavu before it resolves")
    void doesNothingWhenTargetLosesKavuType() {
        addReadyAlphaKavu();
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AmphibiousKavu());
        Permanent changeling = addCreatureReady(player1, new AmoeboidChangeling());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.activateAbilityOfPermanent(player1, changeling, 1, null, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ability still resolves after Alpha Kavu is destroyed in response")
    void resolvesAfterSourceIsDestroyed() {
        addReadyAlphaKavu();
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AmphibiousKavu());
        UUID sourceId = harness.getPermanentId(player1, "Alpha Kavu");

        harness.activateAbility(player1, 0, null, target.getId());
        harness.setHand(player1, List.of(new Terminate()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, sourceId);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Alpha Kavu");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(3);
    }
}
