import { TestBed } from '@angular/core/testing';
import { vi, describe, it, expect, beforeEach, afterEach } from 'vitest';
import { CardService, CardTemplate } from './card.service';

describe('CardService', () => {
  let service: CardService;
  let originalFetch: any;
  let fetchMock: any;

  const mockCard: CardTemplate = {
    id: 'pika-123',
    name: 'Pikachu',
    supertype: 'Pokémon',
    subtypes: ['Basic'],
    hp: 60,
    types: ['Lightning'],
    weaknessMultiplier: 2,
    resistanceValue: 0,
    retreatCost: [],
    attacks: [],
    imageUrl: 'pika.png'
  };

  beforeEach(() => {
    originalFetch = globalThis.fetch;
    fetchMock = vi.fn();
    globalThis.fetch = fetchMock;

    TestBed.configureTestingModule({
      providers: [CardService]
    });
    service = TestBed.inject(CardService);
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
  });

  it('should successfully instantiate CardService', () => {
    expect(service).toBeTruthy();
  });

  // ==========================================
  // SEARCH CARDS
  // ==========================================

  it('should fetch and return cards matching search query', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve([mockCard])
      })
    );

    const result = await service.searchCards('Pika');

    expect(result).toEqual([mockCard]);
    expect(fetchMock).toHaveBeenCalledWith('/api/cards/search?query=Pika');
  });

  it('should throw an error if card search response is not ok', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false
      })
    );

    await expect(service.searchCards('Pika')).rejects.toThrow('Error al buscar cartas');
  });

  // ==========================================
  // GET CARD BY ID
  // ==========================================

  it('should fetch and return a card template by its id', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve(mockCard)
      })
    );

    const result = await service.getCardById('pika-123');

    expect(result).toEqual(mockCard);
    expect(fetchMock).toHaveBeenCalledWith('/api/cards/pika-123');
  });

  it('should throw an error if card ID is not found', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false
      })
    );

    await expect(service.getCardById('invalid-id')).rejects.toThrow('Carta no encontrada');
  });
});
