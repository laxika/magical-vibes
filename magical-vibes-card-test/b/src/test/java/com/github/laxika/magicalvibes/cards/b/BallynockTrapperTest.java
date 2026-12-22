package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.CascadeBluffs;
import com.github.laxika.magicalvibes.cards.d.DuergarAssailant;
import com.github.laxika.magicalvibes.cards.d.DuskdaleWurm;
import com.github.laxika.magicalvibes.cards.g.Glamerdye;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BallynockTrapper.class, CascadeBluffs.class, DuergarAssailant.class, DuskdaleWurm.class, Glamerdye.class})
class BallynockTrapperTest extends BaseCardTest {

    @BeforeEach
    void setUp() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("{T}: Tap target creature taps the chosen creature")
    void tapAbilityTapsTarget() {
        addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Activating the tap ability taps the Trapper")
    void activatingTapsSelf() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());

        assertThat(trapper.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Casting a white spell and accepting untaps the tapped Trapper")
    void whiteSpellUntapsTrapper() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(trapper.isTapped()).isTrue();

        harness.castFromHand(player1, new BallynockTrapper(), "{3}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(trapper.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Declining the white-spell trigger leaves the Trapper tapped")
    void decliningLeavesTrapperTapped() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(trapper.isTapped()).isTrue();

        harness.castFromHand(player1, new BallynockTrapper(), "{3}{W}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(trapper.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Casting a non-white spell does not trigger the untap")
    void nonWhiteSpellDoesNotTrigger() {
        addCreatureReady(player1, new BallynockTrapper());

        harness.castFromHand(player1, new DuskdaleWurm(), "{5}{G}{G}");

        // Only the Wurm spell: the "you may" would be asked only as a trigger above it resolved.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Casting a multicolored white spell triggers the untap")
    void multicoloredWhiteSpellUntapsTrapper() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(trapper.isTapped()).isTrue();

        harness.setHand(player1, List.of(new DuergarAssailant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(trapper.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's white spell does not trigger the untap")
    void opponentWhiteSpellDoesNotTrigger() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(trapper.isTapped()).isTrue();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new BallynockTrapper(), "{3}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.passBothPriorities();

        assertThat(trapper.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Tap ability rejects a player as its target")
    void tapAbilityRejectsNonCreatureTarget() {
        addCreatureReady(player1, new BallynockTrapper());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({BallynockTrapper.class, CascadeBluffs.class})
    @DisplayName("Tap ability rejects a noncreature permanent and leaves the Trapper untapped")
    void tapAbilityRejectsNoncreaturePermanent() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new CascadeBluffs());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(land.isTapped()).isFalse();
        assertThat(trapper.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Activating in response to the white-spell trigger lets the trigger untap the Trapper")
    void activatingInResponseToTriggerStillUntaps() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        harness.castFromHand(player1, new BallynockTrapper(), "{3}{W}");
        assertThat(gd.stack).hasSize(2);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(target.isTapped()).isTrue();
        assertThat(trapper.isTapped()).isTrue();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(trapper.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @CardUsed({BallynockTrapper.class, DuskdaleWurm.class, Glamerdye.class})
    @DisplayName("Changing white to green in the Trapper's text makes green spells trigger it instead of white ones")
    void changedColorWordChangesTriggeringSpells() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        harness.setHand(player1, List.of(new Glamerdye()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, trapper.getId());
        harness.handleListChoice(player1, "WHITE");
        harness.handleListChoice(player1, "GREEN");
        trapper.tap();

        harness.castFromHand(player1, new BallynockTrapper(), "{3}{W}");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(trapper.isTapped()).isTrue();

        // The second Trapper keeps its printed text, so only the changed one triggers.
        harness.castFromHand(player1, new DuskdaleWurm(), "{5}{G}{G}");
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(trapper.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tap ability can target a creature you control")
    void tapAbilityCanTargetYourOwnCreature() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player1, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(trapper.isTapped()).isTrue();
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A summoning-sick Trapper can't activate its tap ability")
    void summoningSickTrapperCannotActivateTapAbility() {
        harness.addToBattlefield(player1, new BallynockTrapper());
        Permanent target = addCreatureReady(player2, new DuskdaleWurm());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untapping the Trapper lets it tap a second creature in the same turn")
    void untappingAllowsAnotherActivationInTheSameTurn() {
        Permanent trapper = addCreatureReady(player1, new BallynockTrapper());
        Permanent firstTarget = addCreatureReady(player2, new DuskdaleWurm());
        Permanent secondTarget = addCreatureReady(player2, new DuskdaleWurm());

        harness.activateAbility(player1, 0, null, firstTarget.getId());
        harness.passBothPriorities();
        harness.castFromHand(player1, new BallynockTrapper(), "{3}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        assertThat(trapper.isTapped()).isFalse();

        harness.activateAbility(player1, 0, null, secondTarget.getId());
        harness.passBothPriorities();

        assertThat(firstTarget.isTapped()).isTrue();
        assertThat(secondTarget.isTapped()).isTrue();
        assertThat(trapper.isTapped()).isTrue();
    }
}
