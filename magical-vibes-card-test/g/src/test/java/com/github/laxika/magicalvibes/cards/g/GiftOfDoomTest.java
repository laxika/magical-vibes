package com.github.laxika.magicalvibes.cards.g;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.e.ExiledDoomsayer;
import com.github.laxika.magicalvibes.cards.a.AssaultSuit;
import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.s.StratusDancer;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GiftOfDoom.class, GrizzlyBears.class, StratusDancer.class})
class GiftOfDoomTest extends BaseCardTest {

    @Test
    @CardUsed({GiftOfDoom.class, StratusDancer.class})
    void castingFaceUpAttachesAndGrantsBothKeywords() {
        Permanent target = addCreatureReady(player2, new StratusDancer());
        harness.setHand(player1, List.of(new GiftOfDoom()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();

        Permanent gift = findPermanent(player1, "Gift of Doom");
        assertThat(gift.getAttachedTo()).isEqualTo(target.getId());
        assertThat(gqs.hasKeyword(gd, target, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @CardUsed({GiftOfDoom.class, StratusDancer.class})
    void sacrificingTheOnlyOtherCreatureLeavesNoLegalHost() {
        Permanent sacrifice = addCreatureReady(player1, new StratusDancer());
        Permanent gift = castFaceDown();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(sacrifice.getId()));

        harness.assertInGraveyard(player1, "Stratus Dancer");
        harness.assertInGraveyard(player1, "Gift of Doom");
        harness.assertNotOnBattlefield(player1, "Gift of Doom");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void turningFaceUpSacrificesAnotherCreatureAndMayAttachAura() {
        Permanent sacrifice = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent gift = castFaceDown();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(sacrifice.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());

        assertThat(gift.isFaceDown()).isFalse();
        assertThat(gift.getAttachedTo()).isEqualTo(target.getId());
        assertThat(gqs.hasKeyword(gd, target, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    void decliningAttachmentLeavesAuraUnattachedWithoutGrantingKeywords() {
        Permanent sacrifice = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent gift = castFaceDown();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(sacrifice.getId()));
        harness.handlePermanentChosen(player1, player1.getId());

        assertThat(gift.isFaceDown()).isFalse();
        assertThat(gift.isAttached()).isFalse();
        harness.assertInGraveyard(player1, "Gift of Doom");
        assertThat(gqs.hasKeyword(gd, target, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    void morphCannotSacrificeGiftOfDoomItself() {
        Permanent gift = castFaceDown();

        assertThatThrownBy(() -> harness.turnFaceUp(
                player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift), List.of(gift.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be sacrificed for this cost");
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class})
    void morphSacrificeAsksTheDeathReplacementBeforeTurningFaceUp() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = addCreatureReady(player1, new GravebaneZombie());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent gift = castFaceDown();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(zombie.getId()));

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(gift.isFaceDown()).isTrue();
        harness.assertOnBattlefield(player1, "Gravebane Zombie");

        harness.handleListChoice(player1, "Put it into its owner's library");

        harness.assertNotOnBattlefield(player1, "Gravebane Zombie");
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
        assertThat(gift.isFaceDown()).isFalse();
        harness.handlePermanentChosen(player1, target.getId());
        assertThat(gift.getAttachedTo()).isEqualTo(target.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new GiftOfDoom()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return findPermanent(player1, "Gift of Doom");
    }

    @Test
    void attachmentDoesNotTargetAndCanEnchantAnOpponentsHexproofCreature() {
        Permanent sacrifice = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        PermanentGrants.keyword(gd, target, Keyword.HEXPROOF);
        Permanent gift = castFaceDown();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(sacrifice.getId()));

        assertThat(gd.stack).isEmpty();
        harness.handlePermanentChosen(player1, target.getId());

        assertThat(gift.getAttachedTo()).isEqualTo(target.getId());
        harness.assertOnBattlefield(player1, "Gift of Doom");
    }

    @Test
    @CardUsed(AngelOfJubilation.class)
    @DisplayName("Turning it face up is a special action, so an Angel of Jubilation doesn't stop the sacrifice")
    void angelsProhibitionDoesNotStopTheSpecialAction() {
        Permanent angel = addCreatureReady(player2, new AngelOfJubilation());
        Permanent sacrifice = addCreatureReady(player1, new GrizzlyBears());
        Permanent gift = castFaceDown();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(sacrifice.getId()));
        harness.handlePermanentChosen(player1, angel.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gift.isFaceDown()).isFalse();
        assertThat(gift.getAttachedTo()).isEqualTo(angel.getId());
    }

    @Test
    @CardUsed({AssaultSuit.class, ExiledDoomsayer.class})
    @DisplayName("A creature that can't be sacrificed can't pay the morph cost, and no mana is spent")
    void creatureThatCannotBeSacrificedCannotPay() {
        harness.addToBattlefield(player2, new ExiledDoomsayer());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new AssaultSuit()).setAttachedTo(bears.getId());
        Permanent gift = castFaceDown();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.turnFaceUp(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(gift), List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gift.isFaceDown()).isTrue();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class, ExiledDoomsayer.class})
    @DisplayName("The sacrifice's replacement is asked for before the mana a cost increase adds is spent")
    void replacementIsAskedBeforeTheManaIsSpent() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        harness.addToBattlefield(player2, new ExiledDoomsayer());
        Permanent zombie = addCreatureReady(player1, new GravebaneZombie());
        Permanent gift = castFaceDown();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(gift),
                List.of(zombie.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        assertThat(gift.isFaceDown()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);

        harness.handleListChoice(player1, "Put it into its owner's library");

        assertThat(gift.isFaceDown()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertNotOnBattlefield(player1, "Gravebane Zombie");
    }
}
