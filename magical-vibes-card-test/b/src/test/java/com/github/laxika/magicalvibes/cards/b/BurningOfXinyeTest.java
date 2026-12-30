package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.ShuGeneral;
import com.github.laxika.magicalvibes.cards.t.TheGitrogMonster;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.cards.z.ZodiacDragon;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BurningOfXinye.class, Forest.class, Mountain.class, ShuGeneral.class,
        TheGitrogMonster.class, ZodiacDragon.class, DarksteelCitadel.class})
class BurningOfXinyeTest extends BaseCardTest {

    private void castBurning() {
        harness.setHand(player1, List.of(new BurningOfXinye()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    @Test
    @DisplayName("Can target only an opponent")
    void cannotTargetController() {
        harness.setHand(player1, List.of(new BurningOfXinye()));
        harness.addMana(player1, ManaColor.RED, 6);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Both players with four or fewer lands lose all their lands")
    void bothPlayersLoseAllLandsWhenFourOrFewer() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player2, new Forest());
        }

        castBurning();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND));
    }

    @Test
    @DisplayName("Controller with more than four lands chooses which four to destroy")
    void controllerChoosesWhichFourToDestroy() {
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player2, new Forest());
        }

        castBurning();

        // Controller (player1) is prompted to choose 4 of their 6 lands.
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.maxCount()).isEqualTo(4);
        assertThat(choice.playerId()).isEqualTo(player1.getId());

        List<UUID> chosen = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .limit(4).map(Permanent::getId).toList();
        harness.handleMultiplePermanentsChosen(player1, chosen);

        // Player1 keeps 2 lands; the opponent's two lands are all destroyed automatically.
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND)).count()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND));
    }

    @Test
    @DisplayName("Neither player may destroy fewer than four of more than four lands")
    void fewerThanFourLandsIsNoAnswer() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Mountain());
            harness.addToBattlefield(player2, new Forest());
        }

        castBurning();

        for (var player : List.of(player1, player2)) {
            List<UUID> lands = gd.playerBattlefields.get(player.getId()).stream().map(Permanent::getId).toList();
            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player, List.of()))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player, lands.subList(0, 3)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.playerBattlefields.get(player.getId())).hasSize(5);
            harness.handleMultiplePermanentsChosen(player, lands.subList(0, 4));
            assertThat(gd.playerBattlefields.get(player.getId())).hasSize(1);
        }
    }

    @Test
    @DisplayName("Controller destroys their lands before the opponent chooses theirs")
    void bothPlayersChooseSequentially() {
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player2, new Forest());
        }

        castBurning();

        // Controller chooses first.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player1.getId());
        List<UUID> p1Chosen = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .limit(4).map(Permanent::getId).toList();
        harness.handleMultiplePermanentsChosen(player1, p1Chosen);

        // Controller's four lands are destroyed immediately (not deferred), leaving 2.
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND)).count()).isEqualTo(2);

        // Now the opponent is prompted.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
        List<UUID> p2Chosen = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .limit(4).map(Permanent::getId).toList();
        harness.handleMultiplePermanentsChosen(player2, p2Chosen);

        assertThat(gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND)).count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deals 4 damage to each creature, killing toughness 4 or less but not larger")
    void dealsFourDamageToEachCreature() {
        harness.addToBattlefield(player1, new ShuGeneral());
        harness.addToBattlefield(player2, new ShuGeneral());
        harness.addToBattlefield(player2, new ZodiacDragon()); // 8/8

        castBurning();

        harness.assertNotOnBattlefield(player1, "Shu General");
        harness.assertNotOnBattlefield(player2, "Shu General");
        harness.assertOnBattlefield(player2, "Zodiac Dragon");
    }

    @Test
    @DisplayName("Does not deal damage to players")
    void doesNotDealDamageToPlayers() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castBurning();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Only lands are destroyed, non-land permanents are merely damaged")
    void onlyLandsDestroyed() {
        harness.addToBattlefield(player1, new ZodiacDragon()); // 8/8 survives
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());

        castBurning();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND));
        harness.assertOnBattlefield(player1, "Zodiac Dragon");
    }

    @Test
    @DisplayName("Destroys four lands as one event for one-or-more land triggers")
    void destroysFourLandsAsOneEvent() {
        harness.addToBattlefield(player1, new TheGitrogMonster());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        castBurning();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Neither player can choose indestructible lands to destroy")
    void indestructibleLandsAreExcludedFromBothPlayersChoices() {
        Permanent controllerCitadel = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());
        Permanent opponentCitadel = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Mountain());
            harness.addToBattlefield(player2, new Forest());
        }

        castBurning();

        PendingInteraction.MultiPermanentChoice controllerChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(controllerChoice).isNotNull();
        assertThat(controllerChoice.playerId()).isEqualTo(player1.getId());
        assertThat(controllerChoice.validIds()).hasSize(5).doesNotContain(controllerCitadel.getId());
        harness.handleMultiplePermanentsChosen(player1, controllerChoice.validIds().subList(0, 4));

        PendingInteraction.MultiPermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(opponentChoice).isNotNull();
        assertThat(opponentChoice.playerId()).isEqualTo(player2.getId());
        assertThat(opponentChoice.validIds()).hasSize(5).doesNotContain(opponentCitadel.getId());
        harness.handleMultiplePermanentsChosen(player2, opponentChoice.validIds().subList(0, 4));

        harness.assertOnBattlefield(player1, "Darksteel Citadel");
        harness.assertOnBattlefield(player2, "Darksteel Citadel");
        assertThat(gd.playerGraveyards.get(player1.getId())).filteredOn(c -> c.hasType(CardType.LAND)).hasSize(4);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Creature damage waits until both players finish destroying their lands")
    void creatureDamageFollowsBothLandChoices() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Mountain());
            harness.addToBattlefield(player2, new Forest());
        }
        Permanent dragon = harness.addToBattlefieldAndReturn(player2, new ZodiacDragon());
        harness.addToBattlefield(player1, new ShuGeneral());

        castBurning();

        assertThat(dragon.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Shu General");
        PendingInteraction.MultiPermanentChoice first =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, first.validIds().subList(0, 4));

        assertThat(dragon.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Shu General");
        PendingInteraction.MultiPermanentChoice second =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player2, second.validIds().subList(0, 4));

        assertThat(dragon.getMarkedDamage()).isEqualTo(4);
        harness.assertOnBattlefield(player2, "Zodiac Dragon");
        harness.assertInGraveyard(player1, "Shu General");
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, WheelOfSunAndMoon.class, DryadArbor.class})
    @DisplayName("The death replacement is asked before any chosen land is destroyed")
    void chosenLandsAskTheDeathReplacementBeforeAnyIsDestroyed() {
        Permanent arbor = setupArborUnderWheelAgainstKalitas();
        List<Permanent> mountains = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            mountains.add(harness.addToBattlefieldAndReturn(player1, new Mountain()));
        }

        castBurning();
        harness.handleMultiplePermanentsChosen(player1, List.of(arbor.getId(),
                mountains.get(0).getId(), mountains.get(1).getId(), mountains.get(2).getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("Put it on the bottom of its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(arbor).containsAll(mountains);

        harness.handleListChoice(player1, "Put it on the bottom of its owner's library");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(card -> card.getName()).contains("Dryad Arbor");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().hasType(CardType.LAND))
                .containsExactly(mountains.get(3));
        harness.assertNotOnBattlefield(player2, "Zombie");
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, WheelOfSunAndMoon.class, DryadArbor.class})
    @DisplayName("Four or fewer lands ask the death replacement before any of them is destroyed")
    void automaticDestructionAsksTheDeathReplacementBeforeAnyLandIsDestroyed() {
        Permanent arbor = setupArborUnderWheelAgainstKalitas();
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());

        castBurning();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("Put it on the bottom of its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(arbor, mountain);

        harness.handleListChoice(player1, "Put it on the bottom of its owner's library");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(card -> card.getName()).contains("Dryad Arbor");
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getCard().hasType(CardType.LAND));
        harness.assertNotOnBattlefield(player2, "Zombie");
    }

    private Permanent setupArborUnderWheelAgainstKalitas() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent wheel = harness.addToBattlefieldAndReturn(player1, new WheelOfSunAndMoon());
        wheel.setAttachedTo(player1.getId());
        return harness.addToBattlefieldAndReturn(player1, new DryadArbor());
    }
}
