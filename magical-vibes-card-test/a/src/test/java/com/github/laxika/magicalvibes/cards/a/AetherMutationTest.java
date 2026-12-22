package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Dodecapod;
import com.github.laxika.magicalvibes.cards.g.GaeasSkyfolk;
import com.github.laxika.magicalvibes.cards.j.Jilt;
import com.github.laxika.magicalvibes.cards.p.PhyrexianArena;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherMutation.class, AphettoExterminator.class, Dodecapod.class, GaeasSkyfolk.class, Jilt.class, PhyrexianArena.class})
class AetherMutationTest extends BaseCardTest {

    @Test
    @DisplayName("Returns the target creature to its owner's hand and creates Saprolings equal to its mana value")
    void returnsTargetCreatureAndCreatesSaprolingsEqualToItsManaValue() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GaeasSkyfolk());
        cast(target);

        harness.assertInHand(player2, "Gaea's Skyfolk");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(2);
    }

    @Test
    @DisplayName("Returning a creature with mana value 4 creates four Saprolings")
    void createsTheTargetManaValueNumberOfTokensForLargerCreatures() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Dodecapod());
        cast(target);

        harness.assertInHand(player2, "Dodecapod");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(4);
    }

    @Test
    @DisplayName("The created tokens are 1/1 green Saproling creatures")
    void createsGreenOneOneSaprolingTokens() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GaeasSkyfolk());
        cast(target);

        assertThat(findPermanents(player1, "Saproling"))
                .hasSize(2)
                .allSatisfy(token -> {
                    assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
                    assertThat(token.getCard().isToken()).isTrue();
                    assertThat(token.getCard().getColor()).isEqualTo(CardColor.GREEN);
                    assertThat(token.getCard().getPower()).isEqualTo(1);
                    assertThat(token.getCard().getToughness()).isEqualTo(1);
                    assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SAPROLING);
                });
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreaturePermanents() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PhyrexianArena());
        harness.setHand(player1, List.of(new AetherMutation()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Can return your own creature, and you get the Saprolings")
    void canReturnYourOwnCreatureAndCreatesTokensForYou() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Dodecapod());
        cast(target);

        harness.assertNotOnBattlefield(player1, "Dodecapod");
        harness.assertInHand(player1, "Dodecapod");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(4);
        assertThat(countPermanents(player2, "Saproling")).isZero();
    }

    @Test
    @DisplayName("Returning a Saproling token creates no tokens and leaves no card in hand")
    void returningSaprolingTokenCreatesNoTokensAndDoesNotPutTokenInHand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GaeasSkyfolk());
        cast(target);
        Permanent saproling = findPermanents(player1, "Saproling").getFirst();

        cast(saproling);

        assertThat(countPermanents(player1, "Saproling")).isEqualTo(1);
        harness.assertNotInHand(player1, "Saproling");
    }

    @Test
    @DisplayName("Creates no tokens when the target leaves the battlefield before resolution")
    void createsNoTokensWhenTargetLeavesBeforeResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Dodecapod());
        harness.setHand(player1, List.of(new AetherMutation(), new Jilt()));
        addMana();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castSorcery(player1, 0, target.getId());
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInHand(player2, "Dodecapod");
        harness.assertNotOnBattlefield(player2, "Dodecapod");
        assertThat(countPermanents(player1, "Saproling")).isZero();
        harness.assertInGraveyard(player1, "Aether Mutation");
    }

    @Test
    @DisplayName("Returning a face-down creature creates no tokens because its mana value was 0")
    void returningFaceDownCreatureCreatesNoTokens() {
        harness.setHand(player1, List.of(new AphettoExterminator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent target = findPermanent(player1, "Aphetto Exterminator");
        assertThat(target.isFaceDown()).isTrue();

        cast(target);

        harness.assertInHand(player1, "Aphetto Exterminator");
        assertThat(countPermanents(player1, "Saproling")).isZero();
    }

    @Test
    @DisplayName("A creature you control but don't own returns to its owner's hand, and you get the Saprolings")
    void returnsStolenCreatureToItsOwnerAndCreatesTokensForYou() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Dodecapod());
        gd.stolenCreatures.put(target.getId(), player2.getId());

        cast(target);

        harness.assertInHand(player2, "Dodecapod");
        harness.assertNotInHand(player1, "Dodecapod");
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(4);
        assertThat(countPermanents(player2, "Saproling")).isZero();
    }

    private void cast(Permanent target) {
        harness.setHand(player1, List.of(new AetherMutation()));
        addMana();
        harness.castAndResolveSorcery(player1, 0, 0, target.getId());
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
