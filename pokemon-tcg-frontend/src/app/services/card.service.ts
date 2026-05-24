import { Injectable } from '@angular/core';

export interface Attack {
  name: string;
  cost: Array<{ type: string; amount: number }>;
  damage: number;
  description: string;
  effectStrategyId: string;
}

export interface CardTemplate {
  id: string;
  name: string;
  supertype: string;
  subtypes: string[];
  hp: number;
  types: string[];
  weaknessType?: string;
  weaknessMultiplier: number;
  resistanceType?: string;
  resistanceValue: number;
  retreatCost: Array<{ type: string; amount: number }>;
  attacks: Attack[];
  trainerEffectStrategyId?: string;
  imageUrl: string;
}

@Injectable({
  providedIn: 'root'
})
export class CardService {

  async searchCards(query: string): Promise<CardTemplate[]> {
    const res = await fetch(`/api/cards/search?query=${encodeURIComponent(query)}`);
    if (!res.ok) {
      throw new Error('Error al buscar cartas');
    }
    return res.json();
  }

  async getCardById(id: string): Promise<CardTemplate> {
    const res = await fetch(`/api/cards/${id}`);
    if (!res.ok) {
      throw new Error('Carta no encontrada');
    }
    return res.json();
  }
}
