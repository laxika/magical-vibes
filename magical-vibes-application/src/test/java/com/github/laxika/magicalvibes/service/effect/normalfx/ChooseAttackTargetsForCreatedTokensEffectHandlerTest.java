package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ChooseAttackTargetsForCreatedTokensEffectHandlerTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PlayerInputService playerInputService;

    private ChooseAttackTargetsForCreatedTokensEffectHandler handler;
    private GameData gd;
    private UUID playerId;
    private UUID opponentId;
    private Permanent token;
    private Permanent planeswalker;
    private Permanent battle;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.orderedPlayerIds.addAll(List.of(playerId, opponentId));
        gd.playerIds.addAll(List.of(playerId, opponentId));
        token = permanent("Token", CardType.CREATURE);
        planeswalker = permanent("Planeswalker", CardType.PLANESWALKER);
        battle = permanent("Battle", CardType.BATTLE);
        battle.setProtectorPlayerId(opponentId);
        gd.playerBattlefields.put(playerId, Collections.synchronizedList(new ArrayList<>(List.of(token))));
        gd.playerBattlefields.put(opponentId,
                Collections.synchronizedList(new ArrayList<>(List.of(planeswalker, battle))));
        lenient().when(gameQueryService.findPermanentById(gd, token.getId())).thenReturn(token);
        lenient().when(gameQueryService.isPlaneswalker(eq(gd), any(Permanent.class)))
                .thenAnswer(invocation -> invocation.getArgument(1) == planeswalker);
        lenient().when(gameQueryService.isBattle(eq(gd), any(Permanent.class)))
                .thenAnswer(invocation -> invocation.getArgument(1) == battle);
        handler = new ChooseAttackTargetsForCreatedTokensEffectHandler(gameQueryService, playerInputService);
        token.enterAttacking(true);
    }

    @Test
    @DisplayName("With no restriction the controller chooses among the opponent, their planeswalker and battle")
    void unrestrictedOffersEverythingAttackable() {
        boolean pending = handler.chooseAttackTargets(gd, playerId, List.of(token.getId()), null);

        assertThat(pending).isTrue();
        verify(playerInputService).beginRuleAnyTargetChoice(eq(gd), eq(playerId),
                eq(List.of(planeswalker.getId(), battle.getId())), eq(List.of(opponentId)), any(), any(GameText.class));
    }

    @Test
    @DisplayName("\"Attacking that player\" attacks the player with no choice, even beside their planeswalker")
    void playerOnlyAttacksThatPlayer() {
        boolean pending = handler.chooseAttackTargets(gd, playerId, List.of(token.getId()),
                new AttackTargetRestriction.Side(opponentId, false));

        assertThat(pending).isFalse();
        assertThat(token.getAttackTarget()).isEqualTo(opponentId);
        verify(playerInputService, never()).beginRuleAnyTargetChoice(any(), any(), anyList(), anyList(), any(),
                any(GameText.class));
    }

    @Test
    @DisplayName("\"That player or a planeswalker they control\" offers the player and their planeswalker, no battle")
    void playerOrPlaneswalkerOffersBothButNoBattle() {
        var side = new AttackTargetRestriction.Side(opponentId, true);

        boolean pending = handler.chooseAttackTargets(gd, playerId, List.of(token.getId()), side);

        assertThat(pending).isTrue();
        verify(playerInputService).beginRuleAnyTargetChoice(eq(gd), eq(playerId), eq(List.of(planeswalker.getId())),
                eq(List.of(opponentId)), any(), any(GameText.class));
        ArgumentCaptor<PermanentChoiceContext> context = ArgumentCaptor.forClass(PermanentChoiceContext.class);
        verify(playerInputService).beginRuleAnyTargetChoice(any(), any(), anyList(), anyList(), context.capture(),
                any(GameText.class));
        assertThat(context.getValue()).isEqualTo(
                new PermanentChoiceContext.TokenAttackTargetChoice(playerId, List.of(token.getId()), side));
    }

    @Test
    @DisplayName("A restriction naming no player leaves the creature not attacking (CR 508.4a)")
    void restrictionWithoutPlayerLeavesItNotAttacking() {
        boolean pending = handler.chooseAttackTargets(gd, playerId, List.of(token.getId()),
                new AttackTargetRestriction.Side(null, true));

        assertThat(pending).isFalse();
        assertThat(token.isAttacking()).isFalse();
    }

    private static Permanent permanent(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return new Permanent(card);
    }
}
