package com.github.laxika.magicalvibes.service.effect.replacement.token;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.JinnieFayTokenReplacementEffect;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import org.springframework.context.annotation.Lazy;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Jinnie Fay, Jetmir's Second's "you may instead create that many 2/2 green Cat creature tokens with haste or that
 * many 3/1 green Dog creature tokens with vigilance", one option per effect instance, ordered with the token count
 * replacements and additions of a token creation event (CR 616.1): applied after Tippy-Toe or a doubler
 * it replaces the tokens they added or doubled too, applied before them the additions and doublers see the Cats or
 * Dogs. Applying it asks the creating player for Cat, Dog or the original tokens, so it is not pure; the event
 * continues through {@code ChoiceHandlerService} once they answer. In a token-copy event
 * ({@link TokenCreationEvent#copyBatch()}) her Cats or Dogs replace the copies and keep the creating effect's
 * instructions for them. Her controller answers: the player the tokens would be created under, after Crafty Cutpurse.
 */
@Component
public class JinnieFayTokenReplacements implements ReplacementCandidateSource<TokenCreationEvent> {

    /** Asks whether a permanent has lost its static abilities, a static "loses all abilities" included (CR 613.1f). */
    @Autowired
    @Lazy
    private GameQueryService gameQueryService;

    private static final String KEY_PREFIX = "JinnieFay:";

    private final PlayerInputService playerInputService;

    public JinnieFayTokenReplacements(@Lazy PlayerInputService playerInputService) {
        this.playerInputService = playerInputService;
    }

    private record Instance(String key, Permanent source) {}

    @Override
    public Class<TokenCreationEvent> eventType() {
        return TokenCreationEvent.class;
    }

    @Override
    public List<ReplacementOption> applicable(GameData gameData, TokenCreationEvent event) {
        return instances(gameData, event).stream()
                .map(instance -> new ReplacementOption(instance.key(),
                        GameText.builder().ref(FaceDownVisibility.ref(gameData, instance.source()))
                                .text(": you may instead create that many Cat or Dog tokens").build(),
                        ReplacementOption.Kind.REPLACEMENT, false))
                .toList();
    }

    @Override
    public TokenCreationEvent transform(GameData gameData, TokenCreationEvent event, ReplacementOption option) {
        throw new IllegalStateException("Jinnie Fay's replacement asks the player and is never previewed");
    }

    @Override
    public ApplyResult<TokenCreationEvent> apply(GameData gameData, TokenCreationEvent event,
                                                 ReplacementOption option) {
        Permanent source = instances(gameData, event).stream()
                .filter(instance -> instance.key().equals(option.key()))
                .map(Instance::source)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Jinnie Fay replacement source left: " + option.key()));
        playerInputService.beginJinnieFayTokenChoice(gameData,
                new ChoiceContext.JinnieFayTokenChoice(creatorOf(gameData, event), source.getCard(), event));
        return new ApplyResult.Suspended<>(event);
    }

    /**
     * The player the tokens would be created under, whose effects these are ("under your control", "if you would
     * create"): Crafty Cutpurse's change applies first; Gather Specimens' change of who they enter under applies after
     * (the Chatterfang ruling).
     */
    private UUID creatorOf(GameData gameData, TokenCreationEvent event) {
        return gameQueryService.resolveTokenCreationController(gameData, event.controllerId(), false);
    }

    private List<Instance> instances(GameData gameData, TokenCreationEvent event) {
        if (event.amount() <= 0) {
            return List.of();
        }
        List<Instance> instances = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(creatorOf(gameData, event), List.of())) {
            if (permanent.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, permanent)
                    || gameData.removesOwnStaticAbility(permanent.getId(), JinnieFayTokenReplacementEffect.class)) {
                continue;
            }
            List<CardEffect> statics = permanent.getCard().getStaticEffects();
            for (int i = 0; i < statics.size(); i++) {
                if (statics.get(i) instanceof JinnieFayTokenReplacementEffect) {
                    instances.add(new Instance(KEY_PREFIX + permanent.getId() + ":" + i, permanent));
                }
            }
        }
        return instances;
    }
}
