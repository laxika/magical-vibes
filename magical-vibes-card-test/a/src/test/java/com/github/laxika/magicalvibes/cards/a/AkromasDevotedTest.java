package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DaruMender;
import com.github.laxika.magicalvibes.cards.m.MistformSeaswift;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AkromasDevoted.class, AvenRedeemer.class, AvenEnvoy.class, DaruMender.class, MistformSeaswift.class})
class AkromasDevotedTest extends BaseCardTest {

    @Test
    @DisplayName("Clerics you control have vigilance, Akroma's Devoted included")
    void givesVigilanceToClericsYouControlIncludingItself() {
        Permanent devoted = harness.addToBattlefieldAndReturn(player1, new AkromasDevoted());
        Permanent redeemer = harness.addToBattlefieldAndReturn(player1, new AvenRedeemer());

        assertThat(gqs.hasKeyword(gd, devoted, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, redeemer, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Opponents' Clerics have vigilance, but no player's non-Clerics do")
    void givesVigilanceToOpponentsClericsButNotNonClerics() {
        harness.addToBattlefield(player1, new AkromasDevoted());
        Permanent envoy = harness.addToBattlefieldAndReturn(player1, new AvenEnvoy());
        Permanent opponentCleric = harness.addToBattlefieldAndReturn(player2, new AvenRedeemer());
        Permanent opponentEnvoy = harness.addToBattlefieldAndReturn(player2, new AvenEnvoy());

        assertThat(gqs.hasKeyword(gd, envoy, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCleric, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentEnvoy, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Clerics lose vigilance when Akroma's Devoted leaves the battlefield")
    void vigilanceEndsWhenDevotedLeavesTheBattlefield() {
        Permanent devoted = harness.addToBattlefieldAndReturn(player1, new AkromasDevoted());
        Permanent redeemer = harness.addToBattlefieldAndReturn(player1, new AvenRedeemer());

        assertThat(gqs.hasKeyword(gd, redeemer, Keyword.VIGILANCE)).isTrue();

        devoted.setMarkedDamage(4);
        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player1, "Akroma's Devoted");
        harness.assertInGraveyard(player1, "Akroma's Devoted");
        assertThat(gqs.hasKeyword(gd, redeemer, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Attacking doesn't cause Clerics to tap, while a non-Cleric attacker taps")
    void attackingClericsStayUntapped() {
        Permanent devoted = addCreatureReady(player1, new AkromasDevoted());
        Permanent redeemer = addCreatureReady(player1, new AvenRedeemer());
        Permanent envoy = addCreatureReady(player1, new AvenEnvoy());

        declareAttackers(List.of(0, 1, 2));

        assertThat(devoted.isTapped()).isFalse();
        assertThat(redeemer.isTapped()).isFalse();
        assertThat(envoy.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A face-down Cleric card has no creature types, so it doesn't have vigilance until it is face up")
    void faceDownClericHasNoVigilance() {
        harness.addToBattlefield(player1, new AkromasDevoted());
        Permanent faceDownMender = faceDown(player1, new DaruMender());
        Permanent faceUpMender = addCreatureReady(player1, new DaruMender());

        assertThat(gqs.hasKeyword(gd, faceDownMender, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, faceUpMender, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("A creature that becomes a Cleric gains vigilance and loses it when it becomes another type")
    void vigilanceFollowsChangingCreatureType() {
        Permanent seaswift = addCreatureReady(player1, new MistformSeaswift());
        harness.addToBattlefield(player1, new AkromasDevoted());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(gqs.hasKeyword(gd, seaswift, Keyword.VIGILANCE)).isFalse();

        becomeCreatureType(CardSubtype.CLERIC);
        assertThat(gqs.hasKeyword(gd, seaswift, Keyword.VIGILANCE)).isTrue();

        becomeCreatureType(CardSubtype.GOBLIN);
        assertThat(gqs.hasKeyword(gd, seaswift, Keyword.VIGILANCE)).isFalse();
    }

    private void becomeCreatureType(CardSubtype subtype) {
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, subtype.name());
    }
}
