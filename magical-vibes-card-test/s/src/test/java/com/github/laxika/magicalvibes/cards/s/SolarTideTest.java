package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.g.GoldMyr;
import com.github.laxika.magicalvibes.cards.p.PastInFlames;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.v.VulshokBerserker;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SolarTide.class, GoldMyr.class, AlphaMyr.class, VulshokBerserker.class, Plains.class, PastInFlames.class})
class SolarTideTest extends BaseCardTest {

    @Test
    @DisplayName("The low-power mode destroys creatures with power 2 or less")
    void destroysLowPowerCreatures() {
        Permanent onePower = harness.addToBattlefieldAndReturn(player1, new GoldMyr());
        Permanent twoPower = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());
        Permanent threePower = harness.addToBattlefieldAndReturn(player2, new VulshokBerserker());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());

        cast(new int[]{0}, List.of());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(onePower);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(twoPower);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(threePower);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(land);
    }

    @Test
    @DisplayName("The high-power mode destroys creatures with power 3 or greater")
    void destroysHighPowerCreatures() {
        Permanent twoPower = harness.addToBattlefieldAndReturn(player1, new AlphaMyr());
        Permanent threePower = harness.addToBattlefieldAndReturn(player2, new VulshokBerserker());

        cast(new int[]{1}, List.of());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(twoPower);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(threePower);
    }

    @Test
    @DisplayName("Choosing both modes sacrifices two lands and destroys all creatures")
    void entwinedSacrificesTwoLandsAndResolvesBothModes() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent onePower = harness.addToBattlefieldAndReturn(player1, new GoldMyr());
        Permanent threePower = harness.addToBattlefieldAndReturn(player2, new VulshokBerserker());

        cast(new int[]{0, 1}, List.of(firstLand.getId(), secondLand.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .doesNotContain(firstLand, secondLand, onePower);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(threePower);
    }

    @Test
    @DisplayName("Cast with a flashback grant, choosing both modes still sacrifices two lands for entwine")
    void flashbackEntwineSacrificesTwoLands() {
        SolarTide tide = new SolarTide();
        harness.setGraveyard(player1, List.of(tide));
        harness.setHand(player1, List.of(new PastInFlames()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent onePower = harness.addToBattlefieldAndReturn(player1, new GoldMyr());
        Permanent threePower = harness.addToBattlefieldAndReturn(player2, new VulshokBerserker());
        addMana();

        harness.ensurePriority(player1);
        harness.getGameService().playFlashbackSpell(gd, player1,
                CastRequest.forCard(gd.playerGraveyards.get(player1.getId()).indexOf(tide))
                .xValue(ChooseOneEffect.encodeModeSelection(1, 2, new int[]{0, 1})).damageAssignments(Map.of())
                .pay(CostPayment.permanents(CostId.ADDITIONAL_COST_SACRIFICE,
                        List.of(firstLand.getId(), secondLand.getId()))).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .doesNotContain(firstLand, secondLand, onePower);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(threePower);
    }

    @Test
    @DisplayName("Choosing both modes requires two lands")
    void entwinedRequiresTwoLands() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.addToBattlefield(player1, new AlphaMyr());

        addMana();
        harness.setHand(player1, List.of(new SolarTide()));

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
    }

    @Test
    @DisplayName("Entwine cannot sacrifice a creature in place of a land")
    void entwinedRejectsNonlandSacrifice() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AlphaMyr());

        addMana();
        harness.setHand(player1, List.of(new SolarTide()));

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(land.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land, creature);
    }

    @Test
    @DisplayName("Power is checked when Solar Tide resolves")
    void checksCurrentPowerAtResolution() {
        Permanent growing = harness.addToBattlefieldAndReturn(player1, new AlphaMyr());
        Permanent shrinking = harness.addToBattlefieldAndReturn(player2, new VulshokBerserker());
        addMana();
        harness.setHand(player1, List.of(new SolarTide()));
        harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, new int[]{0}, List.of());

        PermanentGrants.setPowerBoost(gd, growing, 1);
        PermanentGrants.setPowerBoost(gd, shrinking, -1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(growing);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(shrinking);
        harness.assertInGraveyard(player2, "Vulshok Berserker");
    }

    @Test
    @DisplayName("Entwine sacrifices lands during casting, before creatures are destroyed")
    void paysEntwineBeforeResolution() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());
        addMana();
        harness.setHand(player1, List.of(new SolarTide()));

        harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(firstLand.getId(), secondLand.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(firstLand, secondLand);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(firstLand.getCard(), secondLand.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player2, "Alpha Myr");
    }

    @Test
    @DisplayName("Entwine cannot sacrifice the same land twice")
    void entwinedRejectsDuplicateLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
        addMana();
        harness.setHand(player1, List.of(new SolarTide()));

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(land.getId(), land.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
        harness.assertInHand(player1, "Solar Tide");
    }

    @Test
    @DisplayName("Entwine cannot sacrifice an opponent's land")
    void entwinedRejectsOpponentsLand() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent opposingLand = harness.addToBattlefieldAndReturn(player2, new Plains());
        addMana();
        harness.setHand(player1, List.of(new SolarTide()));

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(ownLand.getId(), opposingLand.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownLand);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingLand);
        harness.assertInHand(player1, "Solar Tide");
    }

    private void cast(int[] modes, List<UUID> sacrificePermanentIds) {
        addMana();
        harness.setHand(player1, List.of(new SolarTide()));
        harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 2, modes, sacrificePermanentIds);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
