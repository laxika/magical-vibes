package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DragonTyrant;
import com.github.laxika.magicalvibes.cards.d.DragonWhelp;
import com.github.laxika.magicalvibes.cards.f.FieryTemper;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.u.Unhinge;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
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

@CardUsed({SunglassesOfUrza.class, DragonWhelp.class, GrizzlyBears.class, LightningBolt.class, DragonTyrant.class,
        FieryTemper.class, Unhinge.class})
class SunglassesOfUrzaTest extends BaseCardTest {

    @Test
    @DisplayName("A red spell can be cast paying its {R} with white mana")
    void castsRedSpellPayingRedWithWhite() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, bearsId);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(bearsId));
    }

    @Test
    @DisplayName("Only the white mana actually needed for the red pip is spent as red")
    void spendsOnlyTheWhiteNeededForTheRedPip() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, bearsId);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.RED)).isEqualTo(0);
    }

    @Test
    @DisplayName("A red spell is playable with only white mana while Sunglasses is in play")
    void redSpellPlayableWithOnlyWhiteWhenPresent() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        Card lightningBolt = gd.playerHands.get(player1.getId()).getFirst();
        ManaPool pool = gd.playerManaPools.get(player1.getId());

        assertThat(harness.getGameActionAvailabilityService()
                .isCardPlayable(gd, player1.getId(), lightningBolt, pool, 0)).isTrue();
    }

    @Test
    @DisplayName("Without Sunglasses, white mana cannot make a red spell playable")
    void redSpellNotPlayableWithOnlyWhiteWithoutSunglasses() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        Card lightningBolt = gd.playerHands.get(player1.getId()).getFirst();
        ManaPool pool = gd.playerManaPools.get(player1.getId());

        assertThat(harness.getGameActionAvailabilityService()
                .isCardPlayable(gd, player1.getId(), lightningBolt, pool, 0)).isFalse();
    }

    @Test
    @DisplayName("A {R} activated ability can be paid with white mana")
    void activatesRedAbilityPayingWithWhite() {
        Permanent dragonWhelp = addCreatureReady(player1, new DragonWhelp());
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, dragonWhelp)).isEqualTo(3);
    }

    @Test
    @DisplayName("Without Sunglasses, white mana cannot pay a {R} ability")
    void cannotPayRedAbilityWithWhiteWithoutSunglasses() {
        addCreatureReady(player1, new DragonWhelp());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Sunglasses only grants the permission to its controller")
    void doesNotGrantPermissionToOpponent() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        Card lightningBolt = gd.playerHands.get(player2.getId()).getFirst();
        ManaPool pool = gd.playerManaPools.get(player2.getId());

        assertThat(harness.getGameActionAvailabilityService()
                .isCardPlayable(gd, player2.getId(), lightningBolt, pool, 0)).isFalse();
    }

    @Test
    @DisplayName("White mana can pay multiple red symbols and generic mana in the same cost")
    void castsCreatureWithMultipleRedSymbolsUsingWhite() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.setHand(player1, List.of(new DragonWhelp()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Dragon Whelp");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Sunglasses does not allow white mana to pay green costs")
    void cannotPayGreenCostWithWhite() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The permission ends when Sunglasses leaves the battlefield")
    void cannotSpendWhiteAsRedAfterSunglassesLeaves() {
        Permanent sunglasses = harness.addToBattlefieldAndReturn(player1, new SunglassesOfUrza());
        Permanent dragonWhelp = addCreatureReady(player1, new DragonWhelp());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, sunglasses));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gqs.getEffectivePower(gd, dragonWhelp)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("White mana can pay an upkeep \"unless you pay {R}{R}{R}{R}\" cost")
    void paysUnlessCostWithWhite() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.addToBattlefield(player1, new DragonTyrant());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Dragon Tyrant");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("White mana can pay a madness cost of {R}")
    void paysMadnessCostWithWhite() {
        harness.addToBattlefield(player1, new SunglassesOfUrza());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new FieryTemper()));
        harness.setHand(player2, List.of(new Unhinge()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
