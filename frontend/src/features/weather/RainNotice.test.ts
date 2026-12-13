import { mount } from '@vue/test-utils';
import { beforeEach, describe, expect, it } from 'vitest';
import RainNotice from './RainNotice.vue';
import { resetWeatherForTesting, useWeather } from './useWeather';

describe('bandeau pluie', () => {
  beforeEach(() => {
    resetWeatherForTesting();
  });

  it('annonce la pluie à venir', async () => {
    const weather = useWeather();
    weather.status.value = 'ready';
    weather.forecast.value = {
      current: {
        time: '2026-12-14T10:15',
        temperature: 6,
        apparentTemperature: 4,
        humidity: 80,
        windSpeed: 10,
        code: 61,
        isDay: true,
      },
      hourly: [
        { time: '2026-12-14T10:00', temperature: 6, precipitationProbability: 10 },
        { time: '2026-12-14T11:00', temperature: 6, precipitationProbability: 70 },
      ],
      daily: [],
    };
    const wrapper = mount(RainNotice);

    expect(wrapper.find('.tag').text()).toBe('Pluie');
    expect(wrapper.text()).toContain('Risque élevé vers 11:00 (70%). Pense au parapluie.');
    weather.forecast.value = { ...weather.forecast.value, hourly: [] };
    await wrapper.vm.$nextTick();
    expect(wrapper.find('.tag').classes()).toContain('ok');
  });

  it('explique une position introuvable', () => {
    useWeather().status.value = 'no-location';

    expect(mount(RainNotice).find('.tag').text()).toBe('Localisation');
  });
});
