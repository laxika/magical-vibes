package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.s.SealOfDoom;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvatarOfDiscord.class, SealOfDoom.class, LibraryOfLeng.class, Unsummon.class})
class AvatarOfDiscordTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding two cards keeps Avatar of Discord")
    void discardingTwoCardsKeepsAvatar() {
        castAvatar(List.of(new SealOfDoom(), new SealOfDoom()));

        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.DiscardChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(firstChoice.remainingCount()).isEqualTo(2);
        assertThat(firstChoice.validIndices()).containsExactly(0, 1);

        harness.handleCardChosen(player1, 0);

        PendingInteraction.DiscardChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(secondChoice.remainingCount()).isEqualTo(1);
        assertThat(secondChoice.validIndices()).containsExactly(0);

        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Avatar of Discord");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Discarding two of three cards keeps the remaining card")
    void discardingTwoOfThreeCardsKeepsRemainingCard() {
        castAvatar(List.of(new SealOfDoom(), new SealOfDoom(), new SealOfDoom()));

        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.DiscardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(choice.remainingCount()).isEqualTo(2);
        assertThat(choice.validIndices()).containsExactly(0, 1, 2);

        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Avatar of Discord");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Declining the discard sacrifices Avatar of Discord")
    void decliningDiscardSacrificesAvatar() {
        castAvatar(List.of(new SealOfDoom(), new SealOfDoom()));

        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Avatar of Discord");
        harness.assertInGraveyard(player1, "Avatar of Discord");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Fewer than two cards automatically sacrifices Avatar of Discord")
    void fewerThanTwoCardsAutomaticallySacrificesAvatar() {
        castAvatar(List.of(new SealOfDoom()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Avatar of Discord");
        harness.assertInGraveyard(player1, "Avatar of Discord");
        harness.assertInHand(player1, "Seal of Doom");
    }

    @Test
    @DisplayName("An empty hand sacrifices Avatar of Discord without a discard prompt")
    void emptyHandSacrificesAvatar() {
        castAvatar(List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Avatar of Discord");
        harness.assertInGraveyard(player1, "Avatar of Discord");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining the discard sacrifices only the Avatar that entered")
    void decliningDiscardDoesNotSacrificeAnotherAvatar() {
        AvatarOfDiscord existingAvatar = new AvatarOfDiscord();
        harness.addToBattlefield(player1, existingAvatar);
        castAvatar(List.of(new SealOfDoom(), new SealOfDoom()));

        harness.handleMayAbilityChosen(player1, false);

        assertThat(findPermanents(player1, "Avatar of Discord"))
                .singleElement().extracting(permanent -> permanent.getCard()).isSameAs(existingAvatar);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .hasSize(1).doesNotContain(existingAvatar);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Library of Leng doesn't replace the discards, as \"unless you discard two cards\" is a cost")
    void libraryOfLengDoesNotReplaceDiscards() {
        SealOfDoom first = new SealOfDoom();
        SealOfDoom second = new SealOfDoom();
        harness.addToBattlefield(player1, new LibraryOfLeng());
        castAvatar(List.of(first, second));

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(first, second);
        harness.assertOnBattlefield(player1, "Avatar of Discord");
    }

    @Test
    @DisplayName("Avatar of Discord returned to hand before its ability resolves isn't sacrificed")
    void avatarReturnedToHandIsNotSacrificed() {
        harness.setHand(player1, List.of(new AvatarOfDiscord()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Unsummon(), new SealOfDoom(), new SealOfDoom()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0,
                findPermanents(player1, "Avatar of Discord").getFirst().getId());
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Avatar of Discord");
        harness.assertNotInGraveyard(player1, "Avatar of Discord");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    private void castAvatar(List<Card> hand) {
        harness.setHand(player1, List.of(new AvatarOfDiscord()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castCreature(player1, 0);
        harness.setHand(player1, hand);
        resolveAllTriggers();
    }
}
