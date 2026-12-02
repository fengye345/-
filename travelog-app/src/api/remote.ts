import { useAppStore } from '../store/appStore';
import { searchCities } from '../lib/citySearch';
import { ApiError } from './errors';
import type { AiAnswer, CityRecord, MemoryBox, PublishedInput } from '../types';

const BASE = (import.meta.env.VITE_API_BASE as string | undefined) ?? 'http://localhost:8080';
const TOKEN_KEY = 'travelog.core.session';
let token: string | null = localStorage.getItem(TOKEN_KEY);
let cityCache: Map<string, string> | null = null;

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  if (!token) await login();
  const res = await fetch(`${BASE}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { 'X-Session-Token': token } : {}),
      ...(init.headers ?? {}),
    },
  });
  const payload = await res.json().catch(() => ({}));
  if (!res.ok || payload.code !== 0) {
    throw new ApiError(String(payload.code ?? `HTTP_${res.status}`), payload.message ?? '服务暂时不可用', res.status);
  }
  return payload.data as T;
}

async function login(): Promise<void> {
  const phone = (import.meta.env.VITE_DEMO_PHONE as string | undefined) ?? '13800000000';
  const res = await fetch(`${BASE}/api/v2/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ phone, code: '123456' }),
  });
  const payload = await res.json();
  if (!res.ok || !payload?.data?.token) throw new ApiError('AUTH_401_01', '无法连接后端', res.status);
  token = payload.data.token as string;
  localStorage.setItem(TOKEN_KEY, token);
}

async function adcodeOf(city: string): Promise<string> {
  if (!cityCache) {
    const cities = await request<Array<{ adcode: string; name: string }>>('/api/v2/cities');
    cityCache = new Map(cities.map((c) => [c.name, c.adcode]));
  }
  const adcode = cityCache.get(city);
  if (!adcode) throw new ApiError('CITY_404_01', `城市 ${city} 不在目录中`, 404);
  return adcode;
}

function mapBox(raw: {
  id: string; title: string; cityName: string; status: string;
}): MemoryBox {
  return {
    id: raw.id,
    title: raw.title,
    kicker: `${raw.cityName} · 私人回忆`,
    city: raw.cityName,
    range: '还没有添加照片',
    cover: '',
    photos: [],
    count: 0,
    status: raw.status === 'DRAFT' ? 'draft' : 'done',
    template: 'magazine',
    privacy: 'private',
    days: [],
  };
}

/** Remote mode: PostgreSQL/Redis/RAG through /api/v2. Enable with VITE_API_MODE=remote. */
export const remoteApi = {
  auth: {
    async login() {
      await login();
      return useAppStore.getState().user;
    },
  },

  cities: {
    search(query: string) {
      const { cities, currentCity } = useAppStore.getState();
      return searchCities(query, cities, currentCity);
    },
    listLit() {
      const { cities } = useAppStore.getState();
      return Object.entries(cities).filter(([, c]) => c.lit).map(([name, c]) => ({ name, ...c }));
    },
  },

  visits: {
    async lightUp(city: string): Promise<CityRecord> {
      const adcode = await adcodeOf(city);
      await request(`/api/v2/locations/manual`, {
        method: 'POST',
        body: JSON.stringify({ cityAdcode: adcode }),
      });
      return useAppStore.getState().lightUp(city);
    },
    async manual(city: string) {
      const adcode = await adcodeOf(city);
      await request(`/api/v2/locations/manual`, {
        method: 'POST',
        body: JSON.stringify({ cityAdcode: adcode }),
      });
      useAppStore.getState().addManualCity(city);
    },
  },

  memory: {
    async create(): Promise<MemoryBox> {
      const city = useAppStore.getState().currentCity || '杭州';
      const adcode = await adcodeOf(city);
      const raw = await request<{ id: string; title: string; cityName: string; status: string }>(
        '/api/v2/memory-boxes',
        { method: 'POST', body: JSON.stringify({ cityAdcode: adcode, title: `${city} · 新的回忆` }) },
      );
      const box = mapBox(raw);
      useAppStore.getState().upsertBox(box);
      return box;
    },
    async saveLink(boxId: string): Promise<MemoryBox | undefined> {
      const share = await request<{ url: string; expiresAt: string }>(
        `/api/v2/memory-boxes/${boxId}/share-links`,
        { method: 'POST', body: JSON.stringify({ ttlHours: 24 }) },
      );
      const box = useAppStore.getState().boxes.find((b) => b.id === boxId);
      if (box) {
        const next = { ...box, shared: true, shareUrl: `${BASE}${share.url}`, shareDays: 1 };
        useAppStore.getState().upsertBox(next);
        return next;
      }
      return box;
    },
    async revokeLink(boxId: string): Promise<void> {
      await request(`/api/v2/memory-boxes/${boxId}/share-links`, { method: 'DELETE' });
      const box = useAppStore.getState().boxes.find((b) => b.id === boxId);
      if (box) useAppStore.getState().upsertBox({ ...box, shared: false, shareUrl: null });
    },
  },

  posts: {
    async publish(input: PublishedInput) {
      return useAppStore.getState().addPost(input);
    },
  },

  // Social matching still uses the local UI model; the v2 session API is used by the backend.
  share: {
    async start() {
      const city = useAppStore.getState().currentCity || '杭州';
      const adcode = await adcodeOf(city);
      await request('/api/v2/share-sessions', {
        method: 'POST',
        body: JSON.stringify({ cityAdcode: adcode }),
      });
      useAppStore.getState().startShare();
    },
    async stop() {
      useAppStore.getState().stopShare();
    },
    async like(userId: string) {
      useAppStore.getState().likeUser(userId);
      return { mutual: false };
    },
  },

  ai: {
    async ask(question: string): Promise<AiAnswer> {
      const city = useAppStore.getState().currentCity || '杭州';
      const adcode = await adcodeOf(city);
      const raw = await request<{ answer: string; noAnswer: boolean }>(
        '/api/v2/ai/chat',
        { method: 'POST', body: JSON.stringify({ cityAdcode: adcode, question }) },
      );
      useAppStore.getState().markAiUsed();
      return { kind: 'route', text: raw.answer };
    },
  },
};
