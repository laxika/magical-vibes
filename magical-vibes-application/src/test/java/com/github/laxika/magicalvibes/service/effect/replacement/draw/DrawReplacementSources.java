package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.DredgeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;

import java.util.List;

import static org.mockito.Mockito.mock;

/** The real replacements of a draw and of a draw instruction, in their order, for tests of what drawing does. */
public final class DrawReplacementSources {

    private DrawReplacementSources() {
    }

    public static List<ReplacementCandidateSource<?>> all(GameQueryService gameQueryService,
                                                          GameLogService gameLogService,
                                                          GameOutcomeService gameOutcomeService,
                                                          InteractionHandlerRegistry interactionHandlerRegistry,
                                                          DredgeSupport dredgeSupport, DrawService drawService,
                                                          PayloadDrawReplacements payloads) {
        return List.of(
                new DrawInstructionReplacements(gameQueryService, gameLogService, drawService),
                new LibraryDrawReplacements(gameQueryService, gameLogService, gameOutcomeService,
                        mock(ExileService.class), mock(GraveyardService.class), mock(AmountEvaluationService.class),
                        interactionHandlerRegistry, drawService),
                payloads,
                new MoreCardsDrawReplacements(gameQueryService, gameLogService, drawService, mock(LifeSupport.class),
                        mock(DepartureService.class)),
                new OtherPlayerDrawReplacements(gameQueryService, gameLogService, drawService,
                        mock(PermanentControlSupport.class)),
                new GraveyardDrawReplacements(gameQueryService, gameLogService, gameOutcomeService,
                        interactionHandlerRegistry, dredgeSupport));
    }
}
