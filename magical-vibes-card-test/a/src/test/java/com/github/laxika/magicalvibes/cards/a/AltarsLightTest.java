package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.MyrRetriever;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SphereOfPurity;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AltarsLight.class, Ornithopter.class, SphereOfPurity.class, AuriokTransfixer.class, AncientDen.class,
        MyrRetriever.class})
class AltarsLightTest extends BaseCardTest {

    private void prepareAltarsLight() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new AltarsLight()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("Exiles target artifact")
    void exilesArtifact() {
        harness.addToBattlefield(player2, new Ornithopter());
        UUID targetId = harness.getPermanentId(player2, "Ornithopter");
        prepareAltarsLight();
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Ornithopter");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Ornithopter"));
    }

    @Test
    @DisplayName("Exiles target enchantment")
    void exilesEnchantment() {
        harness.addToBattlefield(player2, new SphereOfPurity());
        UUID targetId = harness.getPermanentId(player2, "Sphere of Purity");
        prepareAltarsLight();
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Sphere of Purity");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Sphere of Purity"));
    }

    @Test
    @DisplayName("Cannot target a nonartifact, nonenchantment creature")
    void cannotTargetCreature() {
        harness.addToBattlefield(player2, new AuriokTransfixer());
        UUID targetId = harness.getPermanentId(player2, "Auriok Transfixer");

        prepareAltarsLight();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can exile an artifact you control")
    void exilesOwnArtifact() {
        harness.addToBattlefield(player1, new Ornithopter());
        UUID targetId = harness.getPermanentId(player1, "Ornithopter");
        prepareAltarsLight();

        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertNotInGraveyard(player1, "Ornithopter");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Ornithopter"));
    }

    @Test
    @DisplayName("Does not resolve when its target has already left the battlefield")
    void targetLeavesBeforeResolution() {
        harness.addToBattlefield(player2, new Ornithopter());
        UUID targetId = harness.getPermanentId(player2, "Ornithopter");
        prepareAltarsLight();
        harness.setHand(player1, List.of(new AltarsLight(), new AltarsLight()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, targetId);
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertNotInGraveyard(player2, "Ornithopter");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .filteredOn(c -> c.getName().equals("Ornithopter"))
                .hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(c -> c.getName().equals("Altar's Light"))
                .hasSize(2);
    }

    @Test
    @CardUsed({AltarsLight.class, AncientDen.class})
    @DisplayName("Exiles an artifact land")
    void exilesArtifactLand() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new AncientDen()).getId();
        prepareAltarsLight();

        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Ancient Den");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Ancient Den"));
    }

    @Test
    @CardUsed({AltarsLight.class, MyrRetriever.class, Ornithopter.class})
    @DisplayName("Exiling an artifact creature does not trigger its dies ability")
    void exileDoesNotTriggerDiesAbility() {
        harness.setGraveyard(player2, List.of(new Ornithopter()));
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new MyrRetriever()).getId();
        prepareAltarsLight();

        harness.castAndResolveInstant(player1, 0, targetId);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player2, "Ornithopter");
        harness.assertNotInGraveyard(player2, "Myr Retriever");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Myr Retriever"));
    }
}
