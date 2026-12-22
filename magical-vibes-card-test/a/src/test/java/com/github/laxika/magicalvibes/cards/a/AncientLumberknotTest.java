package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.cards.w.WolfStrike;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AncientLumberknot.class, GiantSpider.class, GoblinPiker.class, GrizzlyBears.class, TurnToFrog.class,
        WolfStrike.class})
class AncientLumberknotTest extends BaseCardTest {

    @Test
    @DisplayName("The toughness assignment effect stops when Lumberknot loses all abilities")
    void effectStopsWhenSourceLosesAbilities() {
        Permanent lumberknot = addCreatureReady(player1, new AncientLumberknot());
        Permanent spider = addCreatureReady(player1, new GiantSpider());
        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(4);

        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, lumberknot.getId());

        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(2);
    }

    @Test
    @DisplayName("An unblocked Lumberknot deals damage equal to its toughness")
    void unblockedLumberknotDealsToughnessDamage() {
        addCreatureReady(player1, new AncientLumberknot());

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Two Lumberknots do not multiply toughness combat damage")
    void multipleLumberknotsDoNotMultiplyDamage() {
        addCreatureReady(player1, new AncientLumberknot());
        addCreatureReady(player1, new AncientLumberknot());
        Permanent spider = addCreatureReady(player1, new GiantSpider());

        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(4);
    }


    @Test
    @DisplayName("Ancient Lumberknot assigns combat damage equal to its toughness")
    void ancientLumberknotUsesItsToughness() {
        Permanent lumberknot = addCreatureReady(player1, new AncientLumberknot());

        assertThat(gqs.getEffectiveCombatDamage(gd, lumberknot)).isEqualTo(4);
    }

    @Test
    @DisplayName("A creature you control with greater toughness assigns toughness combat damage")
    void ownCreatureWithGreaterToughnessUsesToughness() {
        addCreatureReady(player1, new AncientLumberknot());
        Permanent spider = addCreatureReady(player1, new GiantSpider());

        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(4);
    }

    @Test
    @DisplayName("Creatures without greater toughness assign power combat damage")
    void creaturesWithoutGreaterToughnessUsePower() {
        addCreatureReady(player1, new AncientLumberknot());
        Permanent piker = addCreatureReady(player1, new GoblinPiker());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.getEffectiveCombatDamage(gd, piker)).isEqualTo(2);
        assertThat(gqs.getEffectiveCombatDamage(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent's creature is not affected")
    void opponentCreatureIsNotAffected() {
        addCreatureReady(player1, new AncientLumberknot());
        Permanent opponentSpider = addCreatureReady(player2, new GiantSpider());

        assertThat(gqs.getEffectiveCombatDamage(gd, opponentSpider)).isEqualTo(2);
    }

    @Test
    @DisplayName("The effect ends when Ancient Lumberknot leaves the battlefield")
    void effectEndsWhenAncientLumberknotLeavesBattlefield() {
        Permanent lumberknot = addCreatureReady(player1, new AncientLumberknot());
        Permanent spider = addCreatureReady(player1, new GiantSpider());

        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(lumberknot);

        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(2);
    }

    @Test
    @DisplayName("A blocking Lumberknot deals damage equal to its toughness to the attacker")
    void blockingLumberknotDealsToughnessDamage() {
        addCreatureReady(player1, new GiantSpider());
        addCreatureReady(player2, new AncientLumberknot());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Giant Spider");
        harness.assertOnBattlefield(player2, "Ancient Lumberknot");
    }

    @Test
    @DisplayName("A spell that deals damage equal to Lumberknot's power uses its real power")
    void noncombatDamageUsesRealPower() {
        Permanent lumberknot = addCreatureReady(player1, new AncientLumberknot());
        Permanent opponentSpider = addCreatureReady(player2, new GiantSpider());

        castWolfStrike(lumberknot, opponentSpider);

        assertThat(gqs.getEffectivePower(gd, lumberknot)).isEqualTo(1);
        assertThat(opponentSpider.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature assigns damage equal to its power again once its power exceeds its toughness")
    void creatureUsesPowerOncePowerExceedsToughness() {
        gd.dayNight = DayNight.NIGHT;
        addCreatureReady(player1, new AncientLumberknot());
        Permanent spider = addCreatureReady(player1, new GiantSpider());
        Permanent firstTarget = addCreatureReady(player2, new GiantSpider());
        Permanent secondTarget = addCreatureReady(player2, new GiantSpider());
        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(4);

        castWolfStrike(spider, firstTarget);
        castWolfStrike(spider, secondTarget);

        assertThat(gqs.getEffectivePower(gd, spider)).isEqualTo(6);
        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(6);
    }

    private void castWolfStrike(Permanent source, Permanent target) {
        harness.setHand(player1, List.of(new WolfStrike()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, List.of(source.getId(), target.getId()));
        harness.passBothPriorities();
    }
}
