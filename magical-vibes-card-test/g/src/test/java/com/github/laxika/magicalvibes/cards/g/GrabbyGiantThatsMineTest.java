package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.ThatsMine;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GrabbyGiantThatsMine.class, ThatsMine.class, Forest.class, Gingerbrute.class})
class GrabbyGiantThatsMineTest extends BaseCardTest {

    @Test
    void adventureCreatesTreasureAndExilesTheCard() {
        GrabbyGiantThatsMine card = new GrabbyGiantThatsMine();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void sacrificesAnArtifactAndDrawsACard() {
        Permanent giant = addCreatureReady(player1, new GrabbyGiantThatsMine());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Gingerbrute());
        GrabbyGiantThatsMine draw = new GrabbyGiantThatsMine();
        harness.setLibrary(player1, List.of(draw));
        addActivationMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(giant.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(artifact);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(artifact.getCard());
        assertThat(gd.playerHands.get(player1.getId())).contains(draw);
    }

    @Test
    void sacrificesALandAndDrawsACard() {
        Permanent giant = addCreatureReady(player1, new GrabbyGiantThatsMine());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        GrabbyGiantThatsMine draw = new GrabbyGiantThatsMine();
        harness.setLibrary(player1, List.of(draw));
        addActivationMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(giant.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(land);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(land.getCard());
        assertThat(gd.playerHands.get(player1.getId())).contains(draw);
    }

    @Test
    void cannotBeActivatedWithoutAnArtifactOrLandToSacrifice() {
        addCreatureReady(player1, new GrabbyGiantThatsMine());
        addActivationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void canActivateWhileTapped() {
        Permanent giant = addCreatureReady(player1, new GrabbyGiantThatsMine());
        giant.tap();
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        GrabbyGiantThatsMine draw = new GrabbyGiantThatsMine();
        harness.setLibrary(player1, List.of(draw));
        addActivationMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(giant.isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(land.getCard());
        assertThat(gd.playerHands.get(player1.getId())).contains(draw);
    }

    @Test
    void canActivateWithSummoningSickness() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new GrabbyGiantThatsMine());
        giant.setSummoningSick(true);
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        GrabbyGiantThatsMine draw = new GrabbyGiantThatsMine();
        harness.setLibrary(player1, List.of(draw));
        addActivationMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(giant.isTapped()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(land.getCard());
        assertThat(gd.playerHands.get(player1.getId())).contains(draw);
    }

    @Test
    void creatureCanBeCastFromExileAfterAdventureResolves() {
        GrabbyGiantThatsMine card = new GrabbyGiantThatsMine();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(card.getId()));
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    void cannotSacrificeAnOpponentsLand() {
        addCreatureReady(player1, new GrabbyGiantThatsMine());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        addActivationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(land);
    }

    private void addActivationMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
    }
}
