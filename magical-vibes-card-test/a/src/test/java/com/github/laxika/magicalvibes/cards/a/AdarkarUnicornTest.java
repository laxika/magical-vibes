package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.f.FalseDawn;
import com.github.laxika.magicalvibes.cards.m.MysticRemora;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CumulativeUpkeepEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdarkarUnicorn.class, BalduvianBears.class, FalseDawn.class, MysticRemora.class})
class AdarkarUnicornTest extends BaseCardTest {

    @BeforeEach
    void giveBothPlayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    private Permanent unicornOnBattlefield() {
        return addCreatureReady(player1, new AdarkarUnicorn());
    }

    private void activateAddU() {
        harness.activateAbility(player1, 0, 0, null, null);
    }

    private void activateAddCU() {
        harness.activateAbility(player1, 0, 1, null, null);
    }

    private Permanent permanentWithCumulativeUpkeep(Player controller, String costPerAge) {
        Permanent permanent = harness.addToBattlefieldAndReturn(controller, new BalduvianBears());
        TestCards.mutableCard(permanent).addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new CumulativeUpkeepEffect(costPerAge));
        return permanent;
    }

    private Permanent permanentWithCumulativeUpkeepU(Player controller) {
        return permanentWithCumulativeUpkeep(controller, "{U}");
    }

    @Test
    @DisplayName("First mode adds one cumulative-upkeep-only blue")
    void firstModeAddsBlue() {
        unicornOnBattlefield();

        activateAddU();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Second mode adds cumulative-upkeep-only {C}{U}")
    void secondModeAddsColorlessAndBlue() {
        unicornOnBattlefield();

        activateAddCU();

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Cumulative-upkeep-only mana cannot pay a normal spell")
    void cannotPayNormalSpell() {
        unicornOnBattlefield();
        activateAddU();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new BalduvianBears()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cumulative-upkeep-only mana pays cumulative upkeep and keeps the permanent")
    void paysCumulativeUpkeep() {
        Permanent unicorn = unicornOnBattlefield();
        Permanent bears = permanentWithCumulativeUpkeepU(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve CU trigger → may-pay

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(bears.getCounterCount(CounterType.AGE)).isEqualTo(1);

        // Mana empties between steps — produce CU mana at payment time (as in real play).
        activateAddU();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isZero();
        assertThat(unicorn.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Declining cumulative upkeep sacrifices the permanent")
    void declineSacrifices() {
        unicornOnBattlefield();
        Permanent bears = permanentWithCumulativeUpkeepU(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        harness.assertInGraveyard(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Second mode pays a cumulative-upkeep cost with its colorless and blue mana")
    void secondModePaysCumulativeUpkeep() {
        unicornOnBattlefield();
        Permanent bears = permanentWithCumulativeUpkeep(player1, "{1}{U}");

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(bears.getCounterCount(CounterType.AGE)).isEqualTo(1);

        activateAddCU();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Both mana from the second mode pay Mystic Remora's upkeep with two age counters")
    void paysIncreasedGenericCumulativeUpkeep() {
        unicornOnBattlefield();
        Permanent remora = harness.addToBattlefieldAndReturn(player1, new MysticRemora());
        remora.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(remora.getCounterCount(CounterType.AGE)).isEqualTo(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        activateAddCU();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(remora);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("One blue mana can't pay an upkeep of two mana, so the permanent is sacrificed")
    void insufficientManaSacrifices() {
        unicornOnBattlefield();
        Permanent remora = harness.addToBattlefieldAndReturn(player1, new MysticRemora());
        remora.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        activateAddU();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Mystic Remora");
        harness.assertInGraveyard(player1, "Mystic Remora");
    }

    @Test
    @DisplayName("The Unicorn as the only mana source is enough to be asked to pay cumulative upkeep")
    void onlyManaSourceStillAsksForPayment() {
        gd.floatingEffects.clear();
        unicornOnBattlefield();
        Permanent remora = harness.addToBattlefieldAndReturn(player1, new MysticRemora());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        activateAddU();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(remora);
    }

    @Test
    @CardUsed({AdarkarUnicorn.class, FalseDawn.class})
    @DisplayName("False Dawn makes the Unicorn's blue mana white, leaving its colorless mana and restriction unchanged")
    void falseDawnReplacesRestrictedBlueWithWhite() {
        unicornOnBattlefield();
        harness.setHand(player1, List.of(new FalseDawn()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveSorcery(player1, 0, 0);

        activateAddCU();

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Activating one mana choice taps the Unicorn and prevents activating the other")
    void choicesShareTapCostAndResolveImmediately() {
        Permanent unicorn = unicornOnBattlefield();

        activateAddU();

        assertThat(unicorn.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(this::activateAddCU).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("A summoning-sick Unicorn cannot activate either tap ability")
    void summoningSicknessPreventsBothChoices() {
        Permanent unicorn = unicornOnBattlefield();
        unicorn.setSummoningSick(true);

        assertThatThrownBy(this::activateAddU).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(this::activateAddCU).isInstanceOf(IllegalStateException.class);

        assertThat(unicorn.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isZero();
    }
}
