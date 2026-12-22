package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Bitterblossom;
import com.github.laxika.magicalvibes.cards.c.CloudSprite;
import com.github.laxika.magicalvibes.cards.d.DidntSayPlease;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.Jump;
import com.github.laxika.magicalvibes.cards.s.SpearOfHeliod;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({
        AlelaArtfulProvocateur.class,
        Bitterblossom.class,
        CloudSprite.class,
        DidntSayPlease.class,
        GrizzlyBears.class,
        Jump.class,
        SpearOfHeliod.class,
        Spellbook.class
})
class AlelaArtfulProvocateurTest extends BaseCardTest {

    @Test
    @DisplayName("Boosts only other flying creatures its controller controls")
    void boostsOwnFlyingCreaturesOnly() {
        AlelaArtfulProvocateur alela = new AlelaArtfulProvocateur();
        alela.setPower(10);
        alela.setToughness(10);
        harness.addToBattlefield(player1, alela);
        harness.addToBattlefield(player1, new CloudSprite());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new CloudSprite());

        Permanent source = findPermanent(player1, "Alela, Artful Provocateur");
        Permanent ownFlying = findPermanent(player1, "Cloud Sprite");
        Permanent ownNonFlying = findPermanent(player1, "Grizzly Bears");
        Permanent opposingFlying = findPermanent(player2, "Cloud Sprite");

        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(10);
        assertThat(gqs.getEffectiveToughness(gd, source)).isEqualTo(10);
        assertThat(gqs.getEffectivePower(gd, ownFlying)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, ownNonFlying)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opposingFlying)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting an artifact spell creates a flying Faerie token")
    void artifactSpellCreatesFlyingFaerieToken() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        harness.setHand(player1, List.of(new Spellbook()));

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        Permanent token = findPermanent(player1, "Faerie");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(token.getCard().getKeywords()).contains(Keyword.FLYING);
    }

    @Test
    @DisplayName("Casting an enchantment spell creates a token, but casting a creature spell does not")
    void enchantmentSpellCreatesTokenAndCreatureSpellDoesNot() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        harness.setHand(player1, List.of(new Bitterblossom()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Faerie")).isEqualTo(1);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Faerie")).isEqualTo(1);
    }

    @Test
    @DisplayName("The token is created before the artifact spell resolves and gets the flying boost")
    void tokenResolvesBeforeArtifactAndReceivesBoost() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        harness.setHand(player1, List.of(new Spellbook()));

        harness.castArtifact(player1, 0);

        assertThat(countPermanents(player1, "Faerie")).isZero();
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Faerie");
        assertThat(countPermanents(player1, "Faerie")).isEqualTo(1);
        assertThat(countPermanents(player1, "Spellbook")).isZero();
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLUE);
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.FAERIE);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);

        resolveAllTriggers();
        assertThat(countPermanents(player1, "Spellbook")).isEqualTo(1);
        assertThat(countPermanents(player1, "Faerie")).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's artifact spell does not create a token")
    void opponentsArtifactSpellDoesNotCreateToken() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Spellbook()));

        harness.castArtifact(player2, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Faerie")).isZero();
        assertThat(countPermanents(player2, "Faerie")).isZero();
        assertThat(countPermanents(player2, "Spellbook")).isEqualTo(1);
    }

    @Test
    @DisplayName("A spell that is both an artifact and an enchantment creates only one token")
    void artifactEnchantmentSpellTriggersOnce() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        harness.setHand(player1, List.of(new SpearOfHeliod()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Spear of Heliod");
        assertThat(countPermanents(player1, "Faerie")).isEqualTo(1);
    }

    @Test
    @DisplayName("The token is still created if the artifact spell is countered in response to the trigger")
    void counteredSpellStillCreatesToken() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        Spellbook spellbook = new Spellbook();
        harness.setHand(player1, List.of(spellbook));
        harness.setHand(player2, List.of(new DidntSayPlease()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castArtifact(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spellbook.getId());

        harness.assertInGraveyard(player1, "Spellbook");
        assertThat(countPermanents(player1, "Faerie")).isZero();

        resolveAllTriggers();

        assertThat(countPermanents(player1, "Faerie")).isEqualTo(1);
        assertThat(countPermanents(player1, "Spellbook")).isZero();
    }

    @Test
    @DisplayName("A creature that gains flying gets the boost while it has flying")
    void boostsCreatureThatGainsFlying() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Jump()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(countPermanents(player1, "Faerie")).isZero();
    }

    @Test
    @DisplayName("Each artifact spell cast creates another token")
    void eachArtifactCastCreatesAnotherToken() {
        harness.addToBattlefield(player1, new AlelaArtfulProvocateur());
        harness.setHand(player1, List.of(new Spellbook(), new Spellbook()));

        harness.castArtifact(player1, 0);
        resolveAllTriggers();
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Faerie")).isEqualTo(2);
    }
}
