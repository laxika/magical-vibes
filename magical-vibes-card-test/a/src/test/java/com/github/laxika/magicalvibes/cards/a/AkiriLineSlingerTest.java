package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SilverskinArmor;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ActOfTreason.class, AkiriLineSlinger.class, GrizzlyBears.class, Ornithopter.class,
        SilverskinArmor.class, Spellbook.class})
class AkiriLineSlingerTest extends BaseCardTest {

    @Test
    @DisplayName("Akiri gets +1/+0 for each artifact its controller controls")
    void getsPowerForEachArtifactYouControl() {
        Permanent akiri = harness.addToBattlefieldAndReturn(player1, new AkiriLineSlinger());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.addToBattlefield(player1, new Spellbook());

        assertThat(gqs.getEffectivePower(gd, akiri)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, akiri)).isEqualTo(3);
    }

    @Test
    @DisplayName("Akiri does not count non-artifacts or artifacts controlled by an opponent")
    void onlyCountsArtifactsYouControl() {
        Permanent akiri = harness.addToBattlefieldAndReturn(player1, new AkiriLineSlinger());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Ornithopter());

        assertThat(gqs.getEffectivePower(gd, akiri)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, akiri)).isEqualTo(3);
    }

    @Test
    @DisplayName("Akiri's power updates when artifacts enter and leave the battlefield")
    void powerUpdatesWithArtifactCount() {
        Permanent akiri = harness.addToBattlefieldAndReturn(player1, new AkiriLineSlinger());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());

        assertThat(gqs.getEffectivePower(gd, akiri)).isEqualTo(1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, artifact));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, akiri)).isZero();
    }

    @Test
    @DisplayName("Akiri counts herself while equipped with an Equipment that makes her an artifact")
    void countsHerselfWhileAnArtifact() {
        Permanent akiri = harness.addToBattlefieldAndReturn(player1, new AkiriLineSlinger());
        Permanent armor = harness.addToBattlefieldAndReturn(player1, new SilverskinArmor());

        assertThat(gqs.getEffectivePower(gd, akiri)).isEqualTo(1);

        armor.setAttachedTo(akiri.getId());

        // +1/+1 from the Armor, and +2/+0 for the Armor and Akiri herself.
        assertThat(gqs.getEffectivePower(gd, akiri)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, akiri)).isEqualTo(4);
    }

    @Test
    @DisplayName("Akiri counts the artifacts of her new controller after a control change")
    void countsNewControllersArtifacts() {
        Permanent akiri = harness.addToBattlefieldAndReturn(player2, new AkiriLineSlinger());
        harness.addToBattlefield(player2, new Ornithopter());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.addToBattlefield(player1, new Spellbook());
        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThat(gqs.getEffectivePower(gd, akiri)).isEqualTo(1);

        harness.castAndResolveSorcery(player1, 0, akiri.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(akiri);
        assertThat(gqs.getEffectivePower(gd, akiri)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, akiri)).isEqualTo(3);
    }
}
