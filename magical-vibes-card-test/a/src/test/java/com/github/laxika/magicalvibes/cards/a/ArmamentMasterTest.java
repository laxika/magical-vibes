package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.n.NimbusWings;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmamentMaster.class, GrizzlyBears.class, LeoninScimitar.class, NimbusWings.class})
class ArmamentMasterTest extends BaseCardTest {

    @Test
    @DisplayName("Other Kor creatures get +2/+2 for each Equipment attached to Armament Master")
    void boostsOtherKorCreaturesForEachAttachedEquipment() {
        Permanent master = addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        Permanent scimitar1 = addScimitarReady(player1);
        Permanent scimitar2 = addScimitarReady(player1);
        scimitar1.setAttachedTo(master.getId());
        scimitar2.setAttachedTo(master.getId());

        assertThat(gqs.getEffectivePower(gd, master)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, master)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(6);
    }

    @Test
    @DisplayName("Does not boost non-Kor creatures")
    void doesNotBoostNonKorCreatures() {
        Permanent master = addMasterReady(player1);
        Permanent bears = addBearsReady(player1);
        Permanent scimitar = addScimitarReady(player1);
        scimitar.setAttachedTo(master.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Only Equipment attached to Armament Master counts")
    void onlyEquipmentAttachedToMasterCounts() {
        Permanent master = addMasterReady(player1);
        Permanent bears = addBearsReady(player1);
        Permanent scimitar = addScimitarReady(player1);
        scimitar.setAttachedTo(bears.getId());

        assertThat(gqs.getEffectivePower(gd, master)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, master)).isEqualTo(2);
    }

    @Test
    @DisplayName("Equipment attached to another creature gives other Kor creatures no boost")
    void equipmentOnAnotherCreatureDoesNotBoostKor() {
        addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        Permanent bears = addBearsReady(player1);
        addScimitarReady(player1).setAttachedTo(bears.getId());

        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boost starts only when the equip ability resolves")
    void boostStartsWhenEquipResolves() {
        addScimitarReady(player1);
        Permanent master = addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, master.getId());
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(2);

        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(4);
    }

    @Test
    @DisplayName("Two equipped Armament Masters boost each other and both boost a third Kor")
    void equippedMastersBoostEachOther() {
        Permanent master1 = addMasterReady(player1);
        Permanent master2 = addMasterReady(player1);
        Permanent thirdKor = addMasterReady(player1);
        addScimitarReady(player1).setAttachedTo(master1.getId());
        addScimitarReady(player1).setAttachedTo(master2.getId());

        assertThat(gqs.getEffectivePower(gd, master1)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, master1)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, master2)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, master2)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, thirdKor)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, thirdKor)).isEqualTo(6);
    }

    @Test
    @DisplayName("Boost follows effects that add or remove the Kor creature type")
    void boostFollowsCurrentCreatureTypes() {
        Permanent master = addMasterReady(player1);
        Permanent formerKor = addMasterReady(player1);
        Permanent bears = addBearsReady(player1);
        addScimitarReady(player1).setAttachedTo(master.getId());

        grantSubtypeUntilEndOfTurn(bears, CardSubtype.KOR, false);
        loseAllCreatureTypesUntilEndOfTurn(formerKor);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, formerKor)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, formerKor)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boost ends when Armament Master leaves the battlefield")
    void boostEndsWhenSourceLeaves() {
        Permanent master = addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        addScimitarReady(player1).setAttachedTo(master.getId());
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(master);

        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not boost Kor creatures an opponent controls")
    void doesNotBoostOpponentsKorCreatures() {
        Permanent master = addMasterReady(player1);
        Permanent opposingKor = addMasterReady(player2);
        Permanent scimitar = addScimitarReady(player1);
        scimitar.setAttachedTo(master.getId());

        assertThat(gqs.getEffectivePower(gd, opposingKor)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposingKor)).isEqualTo(2);
    }

    @Test
    @DisplayName("Counts attached Equipment controlled by an opponent")
    void countsEquipmentControlledByOpponent() {
        Permanent master = addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        Permanent scimitar = addScimitarReady(player2);
        scimitar.setAttachedTo(master.getId());

        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(4);
    }

    @Test
    @DisplayName("Boost updates as Equipment moves between Armament Masters and as the equipped one leaves")
    void updatesBoostWhenEquipmentMovesAndSourceLeaves() {
        Permanent master = addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        Permanent scimitar = addScimitarReady(player1);

        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(2);

        scimitar.setAttachedTo(master.getId());
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(4);

        scimitar.setAttachedTo(otherKor.getId());
        assertThat(gqs.getEffectivePower(gd, master)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, master)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(otherKor);
        scimitar.setAttachedTo(null);
        assertThat(gqs.getEffectivePower(gd, master)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, master)).isEqualTo(2);
    }

    @Test
    @DisplayName("Attached Auras do not increase the Kor boost")
    void attachedAurasDoNotIncreaseKorBoost() {
        Permanent master = addMasterReady(player1);
        Permanent otherKor = addMasterReady(player1);
        Permanent wings = harness.addToBattlefieldAndReturn(player1, new NimbusWings());
        wings.setAttachedTo(master.getId());
        Permanent scimitar = addScimitarReady(player1);
        scimitar.setAttachedTo(master.getId());

        assertThat(gqs.getEffectivePower(gd, master)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, master)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, otherKor)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, otherKor)).isEqualTo(4);
    }

    private Permanent addMasterReady(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new ArmamentMaster());
        perm.setSummoningSick(false);
        return perm;
    }

    private Permanent addBearsReady(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new GrizzlyBears());
        perm.setSummoningSick(false);
        return perm;
    }

    private Permanent addScimitarReady(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new LeoninScimitar());
        perm.setSummoningSick(false);
        return perm;
    }
}
