package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfInnistrad;
import com.github.laxika.magicalvibes.cards.p.PhyrexianArchivist;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AtraxasFall.class, AirElemental.class, AngelicChorus.class, ArchangelElspeth.class,
        Forest.class, FountainOfYouth.class, GrizzlyBears.class, InvasionOfInnistrad.class, PhyrexianArchivist.class})
class AtraxasFallTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a target artifact")
    void destroysArtifact() {
        destroyTarget(new FountainOfYouth(), "Fountain of Youth");
    }

    @Test
    @DisplayName("Destroys a target battle")
    void destroysBattle() {
        Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfInnistrad());
        battle.setCounterCount(CounterType.DEFENSE, 5);
        battle.setProtectorPlayerId(player1.getId());
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        harness.castSorcery(player1, 0, battle.getId());
        harness.assertOnBattlefield(player2, "Invasion of Innistrad");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Invasion of Innistrad");
        harness.assertInGraveyard(player2, "Invasion of Innistrad");
    }

    @Test
    @DisplayName("Destroys a target enchantment")
    void destroysEnchantment() {
        destroyTarget(new AngelicChorus(), "Angelic Chorus");
    }

    @Test
    @DisplayName("Destroys a target creature with flying")
    void destroysCreatureWithFlying() {
        destroyTarget(new AirElemental(), "Air Elemental");
    }

    @Test
    @DisplayName("Destroys a creature that gained flying")
    void destroysCreatureThatGainedFlying() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        PermanentGrants.keywordUntilEndOfTurn(gd, bears, Keyword.FLYING);
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, bears.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Destroys an artifact creature without flying")
    void destroysArtifactCreatureWithoutFlying() {
        destroyTarget(new PhyrexianArchivist(), "Phyrexian Archivist");
    }

    @Test
    @DisplayName("Can destroy an artifact its own controller controls")
    void canDestroyItsControllersArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, artifact.getId());

        harness.assertNotOnBattlefield(player1, "Fountain of Youth");
        harness.assertInGraveyard(player1, "Fountain of Youth");
    }

    @Test
    @DisplayName("Doesn't destroy a creature that loses flying before resolution")
    void doesNotDestroyCreatureThatLosesFlyingBeforeResolution() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();
        harness.castSorcery(player1, 0, elemental.getId());

        PermanentGrants.removeKeywordUntilEndOfTurn(gd, elemental, Keyword.FLYING);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Air Elemental");
        harness.assertNotInGraveyard(player2, "Air Elemental");
        harness.assertInGraveyard(player1, "Atraxa's Fall");
    }

    @Test
    @DisplayName("Doesn't destroy an indestructible artifact")
    void doesNotDestroyIndestructibleArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        PermanentGrants.keywordUntilEndOfTurn(gd, artifact, Keyword.INDESTRUCTIBLE);
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, artifact.getId());

        harness.assertOnBattlefield(player2, "Fountain of Youth");
        harness.assertNotInGraveyard(player2, "Fountain of Youth");
        harness.assertInGraveyard(player1, "Atraxa's Fall");
    }

    @Test
    @DisplayName("Cannot target a creature without flying")
    void cannotTargetCreatureWithoutFlying() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact, battle, enchantment, or creature with flying");
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact, battle, enchantment, or creature with flying");
    }

    @Test
    @DisplayName("Cannot target a planeswalker")
    void cannotTargetPlaneswalker() {
        Permanent elspeth = harness.addToBattlefieldAndReturn(player2, new ArchangelElspeth());
        elspeth.setCounterCount(CounterType.LOYALTY, 4);
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, elspeth.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact, battle, enchantment, or creature with flying");
    }

    private void destroyTarget(Card target, String targetName) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, target);
        harness.setHand(player1, List.of(new AtraxasFall()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, permanent.getId());

        harness.assertNotOnBattlefield(player2, targetName);
        harness.assertInGraveyard(player2, targetName);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
