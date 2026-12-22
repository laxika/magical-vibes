package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Disfigure;
import com.github.laxika.magicalvibes.cards.e.EnergyRefractor;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({ArbalestEngineers.class, Disfigure.class, EnergyRefractor.class, GrizzlyBears.class, Island.class})
class ArbalestEngineersTest extends BaseCardTest {

    @Test
    @DisplayName("Damage mode deals 1 damage to any target")
    void damageModeDealsDamageToPlayer() {
        cast(0, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Counter mode puts a counter on a creature and grants trample and haste")
    void counterModeAddsCounterAndKeywords() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast(1, bears.getId());
        resolveAllTriggers();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Powerstone mode creates a tapped Powerstone token")
    void powerstoneModeCreatesTappedPowerstone() {
        cast(2, null);
        resolveAllTriggers();

        List<Permanent> powerstones = findPermanents(player1, "Powerstone");
        assertThat(powerstones).hasSize(1);
        Permanent powerstone = powerstones.getFirst();
        assertThat(powerstone.getCard().getType()).isEqualTo(CardType.ARTIFACT);
        assertThat(powerstone.getCard().getSubtypes()).containsExactly(CardSubtype.POWERSTONE);
        assertThat(powerstone.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Counter mode cannot target a noncreature permanent")
    void counterModeRejectsNoncreatureTarget() {
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());

        enterAndChooseMode("Put a +1/+1 counter on target creature. It gains trample and haste until end of turn");

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, island.getId()))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("Powerstone mode can be chosen when Arbalest Engineers enters without being cast")
    void canChoosePowerstoneWhenEnteringWithoutBeingCast() {
        enterAndChooseMode("Create a tapped Powerstone token");
        resolveAllTriggers();

        List<Permanent> powerstones = findPermanents(player1, "Powerstone");
        assertThat(powerstones).hasSize(1);
        assertThat(powerstones.getFirst().isTapped()).isTrue();
    }

    @Test
    @DisplayName("Counter mode can target the Arbalest Engineers that just entered")
    void counterModeCanTargetTheEnteringEngineers() {
        Permanent engineers = harness.enterBattlefieldAndReturn(player1, new ArbalestEngineers());
        harness.handleListChoice(player1,
                "Put a +1/+1 counter on target creature. It gains trample and haste until end of turn");
        harness.handlePermanentChosen(player1, engineers.getId());
        resolveAllTriggers();

        assertThat(engineers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, engineers, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, engineers, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Damage mode damages a creature and performs neither of the other modes")
    void damageModeDamagesACreatureWithoutChoosingOtherModes() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ArbalestEngineers());
        cast(0, target.getId());
        resolveAllTriggers();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(findPermanents(player1, "Powerstone")).isEmpty();
    }

    @Test
    @DisplayName("Damage mode still deals damage if Arbalest Engineers dies in response")
    void damageModeResolvesAfterEngineersDies() {
        cast(0, player2.getId());
        disfigureInResponse(findPermanent(player1, "Arbalest Engineers"));
        harness.assertInGraveyard(player1, "Arbalest Engineers");
        harness.assertLife(player2, 20);

        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Counter mode does nothing if its target dies in response")
    void counterModeDoesNothingWhenTargetDies() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        cast(1, bears.getId());
        disfigureInResponse(bears);
        harness.assertInGraveyard(player1, "Grizzly Bears");

        resolveAllTriggers();

        Permanent engineers = findPermanent(player1, "Arbalest Engineers");
        assertThat(engineers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, engineers, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, engineers, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Mana from the created Powerstone can be spent on an artifact spell")
    void powerstoneManaPaysForArtifactSpell() {
        createAndTapPowerstone();
        harness.setHand(player1, List.of(new EnergyRefractor()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Energy Refractor");
    }

    @Test
    @DisplayName("Mana from the created Powerstone can't be spent on a nonartifact spell")
    void powerstoneManaCannotPayForNonartifactSpell() {
        createAndTapPowerstone();
        harness.setHand(player1, List.of(new ArbalestEngineers()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.assertInHand(player1, "Arbalest Engineers");
    }

    private void disfigureInResponse(Permanent target) {
        harness.setHand(player1, List.of(new Disfigure()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void createAndTapPowerstone() {
        cast(2, null);
        resolveAllTriggers();
        Permanent powerstone = findPermanent(player1, "Powerstone");
        powerstone.untap();
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(powerstone), null, null);
        assertThat(powerstone.isTapped()).isTrue();
    }

    private void enterAndChooseMode(String mode) {
        harness.enterBattlefieldAndReturn(player1, new ArbalestEngineers());
        harness.handleListChoice(player1, mode);
    }

    private void cast(int mode, java.util.UUID targetId) {
        harness.setHand(player1, List.of(new ArbalestEngineers()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, switch (mode) {
            case 0 -> "This creature deals 1 damage to any target";
            case 1 -> "Put a +1/+1 counter on target creature. It gains trample and haste until end of turn";
            case 2 -> "Create a tapped Powerstone token";
            default -> throw new IllegalArgumentException("Unexpected mode: " + mode);
        });
        if (targetId != null) {
            harness.handlePermanentChosen(player1, targetId);
        }
    }

}
