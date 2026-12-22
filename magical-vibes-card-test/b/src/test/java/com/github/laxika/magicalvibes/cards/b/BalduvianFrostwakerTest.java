package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredIsland;
import com.github.laxika.magicalvibes.cards.t.ThermalFlux;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalduvianFrostwaker.class, SnowCoveredIsland.class, Plains.class, ThermalFlux.class})
class BalduvianFrostwakerTest extends BaseCardTest {

    @Test
    @DisplayName("Animates a target snow land into a permanent 2/2 blue Elemental with flying")
    void animatesTargetSnowLand() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, snowLand)).containsExactly(CardColor.BLUE);
        assertThat(gqs.effectiveCreatureSubtypes(gd, snowLand)).contains(CardSubtype.ELEMENTAL);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.FLYING)).isTrue();
        assertThat(gqs.isLand(gd, snowLand)).isTrue();
    }

    @Test
    @DisplayName("Permanent animation survives end-of-turn cleanup")
    void animationSurvivesCleanup() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, snowLand)).containsExactly(CardColor.BLUE);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Can target an opponent's snow land")
    void canTargetOpponentsSnowLand() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, snowLand)).containsExactly(CardColor.BLUE);
        assertThat(gqs.effectiveCreatureSubtypes(gd, snowLand)).contains(CardSubtype.ELEMENTAL);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.FLYING)).isTrue();
        assertThat(gqs.isLand(gd, snowLand)).isTrue();
    }

    @Test
    @DisplayName("Cannot target a nonsnow land")
    void cannotTargetNonsnowLand() {
        addReadyFrostwaker(player1);
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, plains.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Activation taps Frostwaker and cannot be repeated while tapped")
    void activationRequiresUntappedSource() {
        Permanent frostwaker = addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        assertThat(frostwaker.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, snowLand.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A summoning-sick Frostwaker cannot activate its tap ability")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new BalduvianFrostwaker());
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, snowLand.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.isCreature(gd, snowLand)).isFalse();
    }

    @Test
    @DisplayName("Activation requires blue mana")
    void cannotActivateWithoutBlueMana() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, snowLand.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.isCreature(gd, snowLand)).isFalse();
    }

    @Test
    @DisplayName("A tapped snow land remains tapped when animated")
    void animationDoesNotUntapTarget() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        snowLand.tap();
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(snowLand.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability does nothing if its target stops being snow before it resolves")
    void fizzlesWhenTargetStopsBeingSnow() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.setHand(player1, List.of(new ThermalFlux()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.castInstant(player1, 0, 1, snowLand.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.isCreature(gd, snowLand)).isFalse();
    }

    @Test
    @DisplayName("An animated land that stops being snow remains a 2/2 flying creature")
    void animationSurvivesLosingSnow() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.setHand(player1, List.of(new ThermalFlux()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();
        harness.castInstant(player1, 0, 1, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasEffectiveSupertype(gd, snowLand, CardSupertype.SNOW)).isFalse();
        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("A land that is snow only until end of turn can be targeted and stays animated afterwards")
    void animatesTemporarilySnowLand() {
        addReadyFrostwaker(player1);
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.setHand(player1, List.of(new ThermalFlux()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, 0, plains.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, plains.getId());
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasEffectiveSupertype(gd, plains, CardSupertype.SNOW)).isFalse();
        assertThat(gqs.isCreature(gd, plains)).isTrue();
        assertThat(gqs.getEffectivePower(gd, plains)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, plains)).isEqualTo(2);
    }

    @Test
    @DisplayName("The ability still resolves and lasts after Frostwaker leaves the battlefield")
    void animationDoesNotDependOnFrostwaker() {
        Permanent frostwaker = addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, frostwaker));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(snowLand);
        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(2);
    }

    @Test
    @DisplayName("An animated land controlled since the turn began can still be tapped for mana")
    void animatedLandStillTapsForMana() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        snowLand.setSummoningSick(false);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();
        harness.tapPermanent(player1, 1);

        assertThat(snowLand.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An animated land that came under its controller's control this turn can't be tapped for mana")
    void newlyControlledAnimatedLandCannotTapForMana() {
        addReadyFrostwaker(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.tapPermanent(player1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(snowLand.isTapped()).isFalse();
    }

    private Permanent addReadyFrostwaker(Player player) {
        return addCreatureReady(player, new BalduvianFrostwaker());
    }

    private Permanent addSnowLand(Player player) {
        return harness.addToBattlefieldAndReturn(player, new SnowCoveredIsland());
    }
}
