package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BesottedKnight;
import com.github.laxika.magicalvibes.cards.c.CandyGrapple;
import com.github.laxika.magicalvibes.cards.e.EdgewallPack;
import com.github.laxika.magicalvibes.cards.s.ScarecrowGuide;
import com.github.laxika.magicalvibes.cards.s.SolitarySanctuary;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgathasChampion.class, ScarecrowGuide.class, BesottedKnight.class})
class AgathasChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Without bargain, entering doesn't fight or trigger")
    void withoutBargainDoesNotFight() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Agatha's Champion");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("When bargained, it and the target creature deal damage equal to their power to each other")
    void withBargainFightsTargetCreature() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());

        castBargainedAndTarget(sacrifice, target);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(findPermanent(player1, "Agatha's Champion").getMarkedDamage()).isEqualTo(3);
        harness.assertInGraveyard(player1, "Scarecrow Guide");
    }

    @Test
    @DisplayName("When bargained, its controller may choose no target even though an opponent has a creature")
    void bargainCanDeclineFightEvenWhenAnOpponentHasACreature() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();

        harness.castKickedCreatureWithPermanent(player1, 0, sacrifice.getId());
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Agatha's Champion");
        harness.assertInGraveyard(player1, "Scarecrow Guide");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Can be bargained when there is no creature to fight")
    void bargainCanFightNoCreature() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();

        harness.castKickedCreatureWithPermanent(player1, 0, sacrifice.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Agatha's Champion");
        harness.assertInGraveyard(player1, "Scarecrow Guide");
    }

    @Test
    @DisplayName("The fight can't target a creature its controller controls")
    void bargainCannotTargetOwnCreature() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();

        harness.addToBattlefield(player2, new BesottedKnight());
        harness.castKickedCreatureWithPermanent(player1, 0, sacrifice.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't be bargained by sacrificing a nontoken creature that is no artifact or enchantment")
    void bargainCannotSacrificeCreature() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();

        assertThatThrownBy(() -> harness.castKickedCreatureWithPermanent(player1, 0, sacrifice.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't be bargained by sacrificing an opponent's artifact")
    void bargainCannotSacrificeOpponentsArtifact() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player2, new ScarecrowGuide());
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();

        assertThatThrownBy(() -> harness.castKickedCreatureWithPermanent(player1, 0, sacrifice.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Scarecrow Guide");
        harness.assertInHand(player1, "Agatha's Champion");
    }

    @Test
    @CardUsed({SolitarySanctuary.class})
    @DisplayName("Fights when bargained by sacrificing an enchantment")
    void fightsWhenBargainedWithEnchantment() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new SolitarySanctuary());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());

        castBargainedAndTarget(sacrifice, target);
        harness.assertInGraveyard(player1, "Solitary Sanctuary");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Besotted Knight");
        assertThat(findPermanent(player1, "Agatha's Champion").getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @CardUsed({EdgewallPack.class})
    @DisplayName("Fights when bargained by sacrificing a creature token")
    void fightsWhenBargainedWithCreatureToken() {
        harness.castFromHand(player1, new EdgewallPack(), "{3}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .findFirst().orElseThrow();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());

        castBargainedAndTarget(token, target);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Besotted Knight");
        assertThat(findPermanent(player1, "Agatha's Champion").getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Doesn't trigger when it is put onto the battlefield without being cast")
    void doesNotFightWhenPutOntoTheBattlefield() {
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());

        harness.enterBattlefieldAndReturn(player1, new AgathasChampion());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(opposing.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({CandyGrapple.class})
    @DisplayName("No damage is dealt if it leaves the battlefield before its ability resolves")
    void noDamageWhenChampionDiesInResponse() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        Permanent opponentsSacrifice = harness.addToBattlefieldAndReturn(player2, new ScarecrowGuide());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        castBargainedAndTarget(sacrifice, target);

        giveOpponentCandyGrapple();
        harness.castKickedInstantWithSacrifice(player2, 0,
                findPermanent(player1, "Agatha's Champion").getId(), opponentsSacrifice.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Agatha's Champion");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({CandyGrapple.class})
    @DisplayName("It isn't dealt damage if the target leaves the battlefield before its ability resolves")
    void noDamageWhenTargetDiesInResponse() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        castBargainedAndTarget(sacrifice, target);

        giveOpponentCandyGrapple();
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.assertInGraveyard(player2, "Besotted Knight");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Agatha's Champion").getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({CandyGrapple.class})
    @DisplayName("The fight uses its power as the ability resolves, not as it entered")
    void fightUsesPowerAtResolution() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ScarecrowGuide());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        castBargainedAndTarget(sacrifice, target);

        giveOpponentCandyGrapple();
        harness.castAndResolveInstant(player2, 0, findPermanent(player1, "Agatha's Champion").getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isEqualTo(1);
        harness.assertInGraveyard(player1, "Agatha's Champion");
    }

    private void castBargainedAndTarget(Permanent sacrifice, Permanent target) {
        harness.setHand(player1, List.of(new AgathasChampion()));
        addMana();
        harness.castKickedCreatureWithPermanent(player1, 0, sacrifice.getId());
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
    }

    private void giveOpponentCandyGrapple() {
        harness.setHand(player2, List.of(new CandyGrapple()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
