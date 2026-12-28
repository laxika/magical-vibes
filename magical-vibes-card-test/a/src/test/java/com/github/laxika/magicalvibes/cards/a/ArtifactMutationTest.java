package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.ChromaticSphere;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SculptingSteel;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArtifactMutation.class, AlloyGolem.class, AncientKavu.class, ChromaticSphere.class,
        Ornithopter.class, SculptingSteel.class})
class ArtifactMutationTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys the artifact and creates Saprolings equal to its mana value")
    void destroysArtifactAndCreatesSaprolings() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlloyGolem());
        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Alloy Golem");
        harness.assertInGraveyard(player2, "Alloy Golem");
        List<Permanent> saprolings = findPermanents(player1, "Saproling");
        assertThat(saprolings).hasSize(6);
        assertThat(saprolings).allSatisfy(saproling -> {
            assertThat(saproling.getCard().isToken()).isTrue();
            assertThat(saproling.getCard().hasType(CardType.CREATURE)).isTrue();
            assertThat(saproling.getCard().getPower()).isEqualTo(1);
            assertThat(saproling.getCard().getToughness()).isEqualTo(1);
            assertThat(saproling.getCard().getColor()).isEqualTo(CardColor.GREEN);
            assertThat(saproling.getCard().getSubtypes()).containsExactly(CardSubtype.SAPROLING);
        });
    }

    @Test
    @DisplayName("Cannot be regenerated when destroying the artifact")
    void cannotBeRegenerated() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlloyGolem());
        WaitingEffects.addRegenerationShields(gd, target.getId(), 1);
        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Alloy Golem");
        harness.assertInGraveyard(player2, "Alloy Golem");
    }

    @Test
    @DisplayName("Creates Saprolings even when the artifact is indestructible")
    void createsSaprolingsWhenArtifactIsIndestructible() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlloyGolem());
        PermanentGrants.keywordUntilEndOfTurn(gd, target, Keyword.INDESTRUCTIBLE);
        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertOnBattlefield(player2, "Alloy Golem");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(6);
    }

    @Test
    @DisplayName("Cannot target a creature")
    void cannotTargetCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AncientKavu());
        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can destroy your own noncreature artifact and creates one Saproling for mana value one")
    void destroysOwnNoncreatureArtifact() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ChromaticSphere());
        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player1, "Chromatic Sphere");
        harness.assertInGraveyard(player1, "Chromatic Sphere");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(1);
        assertThat(countPermanents(player2, "Saproling")).isZero();
    }

    @Test
    @DisplayName("Destroys an artifact with mana value zero without creating Saprolings")
    void createsNoSaprolingsForManaValueZero() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInGraveyard(player2, "Ornithopter");
        assertThat(countPermanents(player1, "Saproling")).isZero();
        assertThat(countPermanents(player2, "Saproling")).isZero();
    }

    @Test
    @DisplayName("Uses the copied mana value of a destroyed artifact that was a copy")
    void usesCopiedManaValue() {
        Permanent sphere = harness.addToBattlefieldAndReturn(player2, new ChromaticSphere());
        harness.setHand(player1, List.of(new SculptingSteel()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, sphere.getId());
        Permanent copy = findPermanent(player1, "Chromatic Sphere");

        harness.setHand(player1, List.of(new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, copy.getId());

        harness.assertInGraveyard(player1, "Sculpting Steel");
        harness.assertOnBattlefield(player2, "Chromatic Sphere");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates no additional Saprolings when its target has already left the battlefield")
    void doesNotCreateTokensForMissingTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ChromaticSphere());
        harness.setHand(player1, List.of(new ArtifactMutation(), new ArtifactMutation()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castInstant(player1, 0, target.getId());
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Chromatic Sphere");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(1);
        assertThat(countPermanents(player2, "Saproling")).isZero();
    }
}
