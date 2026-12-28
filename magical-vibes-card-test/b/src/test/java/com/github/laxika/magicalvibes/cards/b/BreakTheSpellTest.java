package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.u.UpTheBeanstalk;
import com.github.laxika.magicalvibes.cards.t.TuinvaleGuide;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({RestInPeace.class, BreakTheSpell.class, UpTheBeanstalk.class, TuinvaleGuide.class})
class BreakTheSpellTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys an enchantment you control and draws a card")
    void destroysOwnEnchantmentAndDraws() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new UpTheBeanstalk());
        prepareSpell();

        cast(target);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(target);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Destroys an opponent's enchantment without drawing")
    void destroysOpponentsEnchantmentWithoutDrawing() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new UpTheBeanstalk());
        prepareSpell();

        cast(target);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Destroys a token enchantment and draws a card")
    void destroysTokenEnchantmentAndDraws() {
        Card tokenCard = new Card();
        tokenCard.setName("Enchantment Token");
        tokenCard.setType(CardType.ENCHANTMENT);
        tokenCard.setManaCost("");
        tokenCard.setToken(true);
        Permanent target = harness.addToBattlefieldAndReturn(player2, tokenCard);
        prepareSpell();

        cast(target);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not draw when the enchantment is indestructible")
    void indestructibleEnchantmentDoesNotDraw() {
        Card indestructibleCard = new Card();
        indestructibleCard.setName("Indestructible Enchantment");
        indestructibleCard.setType(CardType.ENCHANTMENT);
        indestructibleCard.setManaCost("");
        indestructibleCard.setKeywords(java.util.Set.of(Keyword.INDESTRUCTIBLE));
        Permanent target = harness.addToBattlefieldAndReturn(player1, indestructibleCard);
        prepareSpell();

        cast(target);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Cannot target a creature")
    void cannotTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TuinvaleGuide());
        harness.setHand(player1, List.of(new BreakTheSpell()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Regeneration prevents destruction and the card draw")
    void regeneratedEnchantmentDoesNotDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new UpTheBeanstalk());
        WaitingEffects.addRegenerationShields(gd, target.getId(), 1);
        prepareSpell();

        cast(target);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        assertThat(target.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(target.getId())).isZero();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does not draw if the target leaves before resolution")
    void missingTargetDoesNotDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new UpTheBeanstalk());
        prepareSpell();
        harness.castInstant(player1, 0, target.getId());
        harness.getPermanentRemovalService().removePermanentToHand(gd, target);

        harness.passBothPriorities();

        harness.assertInHand(player1, "Up the Beanstalk");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        harness.assertInGraveyard(player1, "Break the Spell");
    }
    private void prepareSpell() {
        harness.setHand(player1, List.of(new BreakTheSpell()));
        harness.setLibrary(player1, List.of(new TuinvaleGuide()));
        harness.addMana(player1, ManaColor.WHITE, 1);
    }

    @Test
    @DisplayName("Draws when its enchantment is destroyed but exiled by Rest in Peace instead")
    void enchantmentExiledInsteadOfGoingToGraveyardStillDraws() {
        harness.addToBattlefield(player2, new RestInPeace());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new UpTheBeanstalk());
        prepareSpell();

        cast(target);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(target);
        harness.assertNotInGraveyard(player1, "Up the Beanstalk");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Up the Beanstalk"));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    private void cast(Permanent target) {
        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
