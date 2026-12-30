package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.k.KorHaven;
import com.github.laxika.magicalvibes.cards.s.SpinelessThug;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RisingWaters.class, KorHaven.class, SpinelessThug.class, Forest.class})
class RisingWatersTest extends BaseCardTest {

    @Test
    @DisplayName("Tapped lands stay tapped through the untap step while creatures untap normally")
    void landsDontUntap() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent land = addTapped(player1, new KorHaven());
        Permanent creature = addTapped(player1, new SpinelessThug());

        advanceToUpkeep(player1);

        assertThat(land.isTapped()).isTrue();
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The active player chooses one of their own lands to untap at their upkeep")
    void activePlayerUntapsOwnLand() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent landA = addTapped(player1, new KorHaven());
        Permanent landB = addTapped(player1, new Forest());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, landA.getId());

        assertThat(landA.isTapped()).isFalse();
        assertThat(landB.isTapped()).isTrue();
    }

    @Test
    @DisplayName("At an opponent's upkeep only that opponent's lands are offered")
    void opponentChoosesFromTheirOwnLands() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent ownLand = addTapped(player1, new KorHaven());
        Permanent enemyLand = addTapped(player2, new KorHaven());
        Permanent otherEnemyLand = addTapped(player2, new Forest());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        var choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(enemyLand.getId(), otherEnemyLand.getId());

        harness.handlePermanentChosen(player2, enemyLand.getId());

        assertThat(enemyLand.isTapped()).isFalse();
        assertThat(ownLand.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The upkeep choice offers lands but not creatures")
    void upkeepChoiceOffersOnlyLands() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent land = addTapped(player1, new KorHaven());
        Permanent otherLand = addTapped(player1, new Forest());
        Permanent creature = addTapped(player1, new SpinelessThug());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        var choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(land.getId(), otherLand.getId());

        harness.handlePermanentChosen(player1, land.getId());

        assertThat(land.isTapped()).isFalse();
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Lands controlled by another player also stay tapped during their untap step")
    void opponentsLandsAlsoDontUntap() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent opponentLand = addTapped(player2, new KorHaven());

        advanceToUpkeep(player2);
        assertThat(opponentLand.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(opponentLand.isTapped()).isFalse();
    }

    @Test
    @DisplayName("With no lands on the battlefield the upkeep trigger resolves as a no-op")
    void noLandsIsANoOp() {
        harness.addToBattlefield(player1, new RisingWaters());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A player with a land cannot decline the mandatory upkeep choice")
    void upkeepUntapCannotBeDeclined() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent land = addTapped(player1, new KorHaven());
        addTapped(player1, new Forest());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        harness.handlePermanentChosen(player1, land.getId());
        assertThat(land.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An untapped land is not offered: a lone tapped land untaps without asking")
    void untappedLandIsNotOffered() {
        harness.addToBattlefield(player1, new RisingWaters());
        Permanent untappedLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent tappedLand = addTapped(player1, new KorHaven());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(untappedLand.isTapped()).isFalse();
        assertThat(tappedLand.isTapped()).isFalse();
    }

    @Test
    @DisplayName("With only untapped lands the upkeep trigger does nothing")
    void onlyUntappedLandsIsANoOp() {
        harness.addToBattlefield(player1, new RisingWaters());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new KorHaven());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Each copy provides a separate upkeep untap")
    void multipleCopiesUntapSeparately() {
        harness.addToBattlefield(player1, new RisingWaters());
        harness.addToBattlefield(player2, new RisingWaters());
        Permanent landA = addTapped(player1, new KorHaven());
        Permanent landB = addTapped(player1, new Forest());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, landA.getId());

        assertThat(landA.isTapped()).isFalse();
        assertThat(landB.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(landA.isTapped()).isFalse();
        assertThat(landB.isTapped()).isFalse();
    }

    private Permanent addTapped(Player player, Card card) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, card);
        perm.setSummoningSick(false);
        perm.tap();
        return perm;
    }
}
