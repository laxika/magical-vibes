import { TestBed } from '@angular/core/testing';
import { LibraryChoiceService } from './library-choice.service';
import { InteractionPromptNotification, WebsocketService } from './websocket.service';

describe('LibraryChoiceService library search', () => {
  let service: LibraryChoiceService;
  let sent: unknown[];

  beforeEach(() => {
    sent = [];
    TestBed.configureTestingModule({
      providers: [
        LibraryChoiceService,
        { provide: WebsocketService, useValue: { send: (message: unknown) => sent.push(message) } }
      ]
    });
    service = TestBed.inject(LibraryChoiceService);
  });

  function prompt(cardIndices?: number[]): InteractionPromptNotification {
    return {
      prompt: 'Choose a card.', cards: [{ name: 'Divination' }, { name: 'Plains' }], cardIndices, declinable: true
    } as unknown as InteractionPromptNotification;
  }

  it('shows the looked-at cards that cannot be chosen but does not let them be picked', () => {
    service.handleChooseCardFromLibrary(prompt([0]));

    expect(service.librarySearchCards.length).toBe(2);
    service.chooseLibraryCard(1);
    expect(sent.length).toBe(0);
    expect(service.searchingLibrary).toBe(true);

    service.chooseLibraryCard(0);
    expect(sent.length).toBe(1);
    expect(service.searchingLibrary).toBe(false);
  });

  it('lets every card be picked when the prompt names no selectable ones', () => {
    service.handleChooseCardFromLibrary(prompt());

    service.chooseLibraryCard(1);
    expect(sent.length).toBe(1);
  });
});
