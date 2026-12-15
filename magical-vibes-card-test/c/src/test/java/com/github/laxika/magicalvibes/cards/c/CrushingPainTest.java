package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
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

@CardUsed({CrushingPain.class, AvatarOfMight.class, GrizzlyBears.class, Mountain.class, Shock.class, Unsummon.class})
class CrushingPainTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 6 damage to a creature that was dealt damage this turn")
    void killsDamagedCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        DamageHistoryFixtures.damageToPermanent(gd, bears.getId());

        harness.setHand(player1, List.of(new CrushingPain()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Marks 6 damage on a creature that survives")
    void marksDamageOnSurvivor() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player2, new AvatarOfMight());
        DamageHistoryFixtures.damageToPermanent(gd, avatar.getId());

        harness.setHand(player1, List.of(new CrushingPain()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, avatar.getId());

        harness.assertOnBattlefield(player2, "Avatar of Might");
        assertThat(avatar.getMarkedDamage()).isEqualTo(6);
    }

    @Test
    @DisplayName("Cannot target a creature that was not dealt damage this turn")
    void cannotTargetUndamagedCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CrushingPain()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent even if it was dealt damage this turn")
    void cannotTargetDamagedNoncreaturePermanent() {
        Permanent mountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        DamageHistoryFixtures.damageToPermanent(gd, mountain.getId());

        harness.setHand(player1, List.of(new CrushingPain()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, mountain.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target a creature damaged by another spell this turn")
    void canTargetCreatureDamagedByAnotherSpell() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player2, new AvatarOfMight());

        harness.setHand(player1, List.of(new Shock(), new CrushingPain()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, avatar.getId());
        assertThat(avatar.getMarkedDamage()).isEqualTo(2);

        harness.castAndResolveInstant(player1, 0, avatar.getId());

        harness.assertNotOnBattlefield(player2, "Avatar of Might");
        harness.assertInGraveyard(player2, "Avatar of Might");
    }

    @Test
    @DisplayName("A creature remains eligible after its marked damage is removed in the same turn")
    void canTargetAfterMarkedDamageIsRemoved() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarOfMight());
        harness.setHand(player1, List.of(new Shock(), new CrushingPain()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, avatar.getId());
        assertThat(avatar.getMarkedDamage()).isEqualTo(2);
        avatar.setMarkedDamage(0);

        harness.castAndResolveInstant(player1, 0, avatar.getId());

        harness.assertOnBattlefield(player1, "Avatar of Might");
        assertThat(avatar.getMarkedDamage()).isEqualTo(6);
    }

    @Test
    @DisplayName("Damage dealt in the previous turn does not make a creature eligible")
    void cannotTargetCreatureDamagedLastTurn() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player2, new AvatarOfMight());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, avatar.getId());

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new CrushingPain()));
        harness.addMana(player2, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, avatar.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Avatar of Might");
    }

    @Test
    @DisplayName("Does not deal damage when the target leaves before resolution")
    void fizzlesWhenTargetIsReturnedToHand() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player2, new AvatarOfMight());
        harness.setHand(player1, List.of(new Shock(), new CrushingPain()));
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, avatar.getId());

        harness.castInstant(player1, 0, avatar.getId());
        harness.castAndResolveInstant(player2, 0, avatar.getId());
        harness.passBothPriorities();

        harness.assertInHand(player2, "Avatar of Might");
        harness.assertNotInGraveyard(player2, "Avatar of Might");
        harness.assertInGraveyard(player1, "Crushing Pain");
        assertThat(gd.stack).isEmpty();
    }
}
