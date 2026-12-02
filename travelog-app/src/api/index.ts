import { useAppStore } from '../store/appStore';
import { searchCities } from '../lib/citySearch';
import type { AiAnswer, PublishedInput } from '../types';
import { ApiError } from './errors';
import { remoteApi } from './remote';

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

export const localApi = {
  auth: {
    async login() {
      await delay(320);
      return useAppStore.getState().user;
    },
  },

  cities: {
    /** Pure search over the bundled city index; lit state comes from the store. */
    search(query: string) {
      const { cities, currentCity } = useAppStore.getState();
      return searchCities(query, cities, currentCity);
    },
    listLit() {
      const { cities } = useAppStore.getState();
      return Object.entries(cities)
        .filter(([, c]) => c.lit)
        .map(([name, c]) => ({ name, ...c }));
    },
  },

  visits: {
    async lightUp(city: string) {
      await delay(650);
      return useAppStore.getState().lightUp(city);
    },
    async manual(city: string) {
      await delay(500);
      useAppStore.getState().addManualCity(city);
    },
  },

  memory: {
    async create() {
      await delay(1350);
      return useAppStore.getState().createBox();
    },
    async saveLink(boxId: string) {
      await delay(600);
      useAppStore.getState().shareBox(boxId);
      return useAppStore.getState().boxes.find((b) => b.id === boxId);
    },
    async revokeLink(boxId: string) {
      await delay(300);
      useAppStore.getState().revokeBoxShare(boxId);
    },
  },

  posts: {
    async publish(input: PublishedInput) {
      if (input.text.length > 500) {
        throw new ApiError('POST_422_01', '内容超过 500 字', 422);
      }
      await delay(1200);
      return useAppStore.getState().addPost(input);
    },
  },

  share: {
    async start() {
      await delay(400);
      useAppStore.getState().startShare();
    },
    async stop() {
      await delay(200);
      useAppStore.getState().stopShare();
    },
    async like(userId: string) {
      await delay(350);
      const store = useAppStore.getState();
      if (store.share.likes.includes(userId)) {
        throw new ApiError('SHARE_429_01', '已经表达过喜欢', 429);
      }
      store.likeUser(userId);
      const mutual = userId === 'u1';
      if (mutual) store.match(userId);
      return { mutual };
    },
  },

  ai: {
    async ask(question: string): Promise<AiAnswer> {
      const store = useAppStore.getState();
      if (store.ai.used >= store.ai.quota) {
        throw new ApiError('AI_429_01', '今日 AI 额度已用尽', 429);
      }
      store.markAiUsed();
      await delay(1150);
      return {
        kind: 'route',
        text: '当前是产品原型，AI 还没有接入实时天气、客流和营业数据。为了避免用假数据演示，我不会生成虚构的路线、餐厅或人流判断；接入真实数据后再给出可直接执行的建议。',
      };
    },
  },
};

export const api = (
  (import.meta.env.VITE_API_MODE as string | undefined) === 'remote' ? remoteApi : localApi
) as typeof localApi;

export { ApiError } from './errors';
