package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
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

@CardUsed({EmrakulTheExigentDoom.class, Forest.class, GrizzlyBears.class, Shock.class})
class EmrakulTheExigentDoomTest extends BaseCardTest {

    @Test
    @DisplayName("Casting it untaps all lands you control but not an opponent's")
    void castTriggerUntapsYourLands() {
        Permanent myLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        myLand.tap();
        otherLand.tap();
        opponentLand.tap();

        harness.castFromHand(player1, new EmrakulTheExigentDoom(), "{10}");
        harness.passBothPriorities();

        assertThat(myLand.isTapped()).isFalse();
        assertThat(otherLand.isTapped()).isFalse();
        assertThat(opponentLand.isTapped()).isTrue();

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Emrakul, the Exigent Doom");
    }

    @Test
    @DisplayName("Ward is paid by sacrificing three permanents")
    void wardPaidBySacrificingThreePermanents() {
        Permanent emrakul = harness.addToBattlefieldAndReturn(player1, new EmrakulTheExigentDoom());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, emrakul.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(emrakul.getMarkedDamage()).isEqualTo(2);
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Ward counters the spell when the opponent declines to sacrifice")
    void wardCountersWhenDeclined() {
        Permanent emrakul = harness.addToBattlefieldAndReturn(player1, new EmrakulTheExigentDoom());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, emrakul.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(3);
        assertThat(emrakul.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Hand ability exiles it and gives the target land a {C}{C} ability")
    void handAbilityGrantsColorlessManaAbility() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        EmrakulTheExigentDoom emrakul = new EmrakulTheExigentDoom();
        harness.setHand(player1, List.of(emrakul));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateHandAbility(player1, 0, land.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(emrakul.getId())).isNotNull();

        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Can be cast from exile, which ends the land's granted ability")
    void castFromExileEndsGrant() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        EmrakulTheExigentDoom emrakul = new EmrakulTheExigentDoom();
        harness.setHand(player1, List.of(emrakul));
        harness.addMana(player1, ManaColor.COLORLESS, 13);

        harness.activateHandAbility(player1, 0, land.getId());
        harness.passBothPriorities();

        harness.castFromExile(player1, emrakul.getId());

        assertThat(gd.findExiledCard(emrakul.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot be cast from exile if the hand ability never resolved")
    void cannotCastFromExileWithoutResolvedAbility() {
        EmrakulTheExigentDoom emrakul = new EmrakulTheExigentDoom();
        harness.setExile(player1, List.of(emrakul));
        harness.addMana(player1, ManaColor.COLORLESS, 10);

        assertThatThrownBy(() -> harness.castFromExile(player1, emrakul.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
