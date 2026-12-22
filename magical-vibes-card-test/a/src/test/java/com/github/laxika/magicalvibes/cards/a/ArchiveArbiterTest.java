package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BrassKnuckles;
import com.github.laxika.magicalvibes.cards.b.BrokersAscendancy;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchiveArbiter.class, BrassKnuckles.class, BrokersAscendancy.class, Forest.class, GrizzlyBears.class,
        Unsummon.class})
class ArchiveArbiterTest extends BaseCardTest {

    @Test
    @DisplayName("Destroy mode destroys a noncreature artifact")
    void destroysNoncreatureArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new BrassKnuckles());

        castArchiveArbiter();
        harness.handleListChoice(player1, "Destroy target noncreature, nonland permanent.");
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Brass Knuckles");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Destroy mode destroys an enchantment")
    void destroysEnchantment() {
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new BrokersAscendancy());

        castArchiveArbiter();
        harness.handleListChoice(player1, "Destroy target noncreature, nonland permanent.");
        harness.handlePermanentChosen(player1, enchantment.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Brokers Ascendancy");
    }

    @Test
    @DisplayName("Destroy mode cannot target a creature or a land")
    void cannotTargetCreatureOrLand() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new BrassKnuckles());

        castArchiveArbiter();
        harness.handleListChoice(player1, "Destroy target noncreature, nonland permanent.");

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, land.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertInGraveyard(player2, "Brass Knuckles");
    }

    @Test
    @DisplayName("Life mode gains 4 life")
    void gainsFourLife() {
        castArchiveArbiter();
        harness.handleListChoice(player1, "You gain 4 life.");
        harness.passBothPriorities();

        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Destroy mode can't be chosen when the only permanents are creatures, including artifact creatures, and lands")
    void destroyModeIsNotOfferedWithoutLegalTarget() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new ArchiveArbiter());

        castArchiveArbiter();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("You gain 4 life.");
        harness.handleListChoice(player1, "You gain 4 life.");
        harness.passBothPriorities();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Destroy mode can destroy a noncreature artifact you control")
    void destroysOwnNoncreatureArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BrassKnuckles());

        castArchiveArbiter();
        harness.handleListChoice(player1, "Destroy target noncreature, nonland permanent.");
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Brass Knuckles");
        harness.assertOnBattlefield(player1, "Archive Arbiter");
    }

    @Test
    @DisplayName("Destroy mode still resolves after Archive Arbiter leaves the battlefield")
    void destroyModeResolvesAfterSourceLeaves() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new BrassKnuckles());

        castArchiveArbiter();
        harness.handleListChoice(player1, "Destroy target noncreature, nonland permanent.");
        harness.handlePermanentChosen(player1, artifact.getId());

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Archive Arbiter"));
        harness.passBothPriorities();
        harness.assertInHand(player1, "Archive Arbiter");
        harness.assertOnBattlefield(player2, "Brass Knuckles");

        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Brass Knuckles");
    }

    private void castArchiveArbiter() {
        harness.castFromHand(player1, new ArchiveArbiter(), "{6}");
        harness.passBothPriorities();
    }
}
